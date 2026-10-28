"""
Прототип серверной логики видеохостинга.
Процедурная реализация (Этап 3).

Структура проекта:
  videohost.py          — этот файл
  storage/              — файловое хранилище видео (создаётся автоматически)
  db/videohosting.db    — база данных SQLite (создаётся автоматически)
"""

import os
import sys
import shutil
import sqlite3
import datetime
import webbrowser
import threading
from http.server import HTTPServer, SimpleHTTPRequestHandler

# ============================================================
# Константы и настройки
# ============================================================
BASE_DIR = os.path.dirname(os.path.abspath(__file__))
STORAGE_DIR = os.path.join(BASE_DIR, "storage")
DB_PATH = os.path.join(BASE_DIR, "db", "videohosting.db")

ALLOWED_EXTENSIONS = {".mp4", ".mov", ".mkv", ".webm", ".avi"}
MAX_FILE_SIZE_BYTES = 500 * 1024 * 1024  # 500 МБ
PAGE_SIZE = 5

# ============================================================
# Инициализация окружения
# ============================================================
os.makedirs(STORAGE_DIR, exist_ok=True)
os.makedirs(os.path.dirname(DB_PATH), exist_ok=True)


def get_connection():
    """Получить соединение с SQLite."""
    conn = sqlite3.connect(DB_PATH)
    conn.row_factory = sqlite3.Row
    return conn


def init_db():
    """Создать таблицы и заполнить тестовыми данными при первом запуске."""
    conn = get_connection()
    cur = conn.cursor()

    cur.execute("""
        CREATE TABLE IF NOT EXISTS users (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            username TEXT NOT NULL UNIQUE
        )
    """)
    cur.execute("""
        CREATE TABLE IF NOT EXISTS categories (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            name TEXT NOT NULL UNIQUE
        )
    """)
    cur.execute("""
        CREATE TABLE IF NOT EXISTS videos (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            title TEXT NOT NULL,
            description TEXT,
            category_id INTEGER NOT NULL,
            user_id INTEGER NOT NULL,
            views INTEGER DEFAULT 0,
            file_path TEXT,
            file_size_bytes INTEGER,
            upload_date TEXT,
            FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE RESTRICT,
            FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE RESTRICT
        )
    """)
    cur.execute("""
        CREATE TABLE IF NOT EXISTS comments (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            video_id INTEGER NOT NULL,
            user_id INTEGER NOT NULL,
            text TEXT NOT NULL,
            created_at TEXT,
            FOREIGN KEY (video_id) REFERENCES videos(id) ON DELETE CASCADE,
            FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE RESTRICT
        )
    """)

    # Тестовые данные (только если таблицы пустые)
    if cur.execute("SELECT COUNT(*) FROM users").fetchone()[0] == 0:
        cur.executemany("INSERT INTO users (username) VALUES (?)", [
            ("Администратор",),
            ("Тестовый_Пользователь",),
        ])
    if cur.execute("SELECT COUNT(*) FROM categories").fetchone()[0] == 0:
        cur.executemany("INSERT INTO categories (name) VALUES (?)", [
            ("Образование",),
            ("Развлечения",),
            ("Технологии",),
        ])

    conn.commit()
    conn.close()


# ============================================================
# Валидация файла
# ============================================================
def validate_video_file(source_path):
    """Проверка существования, расширения и размера файла."""
    if not os.path.isfile(source_path):
        return False, "Файл не найден по указанному пути"

    ext = os.path.splitext(source_path)[1].lower()
    if ext not in ALLOWED_EXTENSIONS:
        allowed = ", ".join(sorted(ALLOWED_EXTENSIONS))
        return False, f"Недопустимый формат '{ext}'. Разрешены: {allowed}"

    size = os.path.getsize(source_path)
    if size == 0:
        return False, "Файл пуст"
    if size > MAX_FILE_SIZE_BYTES:
        mb = size / 1024 / 1024
        return False, f"Размер {mb:.1f} МБ превышает лимит 500 МБ"

    return True, "OK"


# ============================================================
# Алгоритм 1: Загрузка видео
# ============================================================
def upload_video(source_path, title, description, category_id, user_id):
    """Валидация → копирование в хранилище → регистрация в БД."""
    ok, message = validate_video_file(source_path)
    if not ok:
        print(f"[Отклонено] {message}")
        return None

    conn = get_connection()
    cur = conn.cursor()

    if cur.execute("SELECT 1 FROM categories WHERE id = ?", (category_id,)).fetchone() is None:
        print("[Отклонено] Категория не существует")
        conn.close()
        return None
    if cur.execute("SELECT 1 FROM users WHERE id = ?", (user_id,)).fetchone() is None:
        print("[Отклонено] Пользователь не существует")
        conn.close()
        return None

    # Определяем новый ID и путь в хранилище
    ext = os.path.splitext(source_path)[1].lower()
    next_id = (cur.execute("SELECT MAX(id) FROM videos").fetchone()[0] or 0) + 1
    stored_name = f"{next_id}{ext}"
    dest_path = os.path.join(STORAGE_DIR, stored_name)

    try:
        shutil.copy2(source_path, dest_path)
    except OSError as e:
        print(f"[Ошибка] Не удалось скопировать файл: {e}")
        conn.close()
        return None

    cur.execute("""
        INSERT INTO videos (title, description, category_id, user_id, views,
                            file_path, file_size_bytes, upload_date)
        VALUES (?, ?, ?, ?, 0, ?, ?, ?)
    """, (title, description, category_id, user_id, dest_path,
          os.path.getsize(dest_path), datetime.date.today().isoformat()))
    conn.commit()
    conn.close()
    print(f"[Успех] Видео загружено: {dest_path}")
    return next_id


# ============================================================
# Алгоритм 2: Поиск с ранжированием и пагинацией
# ============================================================
def search_videos(keyword, page=1):
    """
    Фильтрация (O(N)) → ранжирование по просмотрам (O(M log M)) → пагинация (O(p)).
    """
    if page < 1:
        print("[Ошибка] Номер страницы должен быть больше 0")
        return

    conn = get_connection()
    cur = conn.cursor()
    pattern = f"%{keyword.lower()}%"

    cur.execute("""
        SELECT id, title, views, category_id
        FROM videos
        WHERE LOWER(title) LIKE ? OR LOWER(description) LIKE ?
        ORDER BY views DESC
    """, (pattern, pattern))
    rows = cur.fetchall()
    conn.close()

    if not rows:
        print("По вашему запросу ничего не найдено.")
        return

    total_pages = (len(rows) - 1) // PAGE_SIZE + 1
    if page > total_pages:
        print(f"Страница {page} выходит за пределы. Всего страниц: {total_pages}")
        return

    start = (page - 1) * PAGE_SIZE
    end = start + PAGE_SIZE
    page_rows = rows[start:end]

    print(f"\n--- Результаты поиска (страница {page} из {total_pages}) ---")
    for r in page_rows:
        print(f"[ID: {r['id']}] {r['title']} | Просмотров: {r['views']} | Категория ID: {r['category_id']}")
    print(f"Всего найдено: {len(rows)} видео.")


# ============================================================
# Алгоритм 3: Список всех видео
# ============================================================
def list_all_videos():
    conn = get_connection()
    cur = conn.cursor()
    cur.execute("SELECT id, title, views, upload_date FROM videos ORDER BY upload_date DESC")
    rows = cur.fetchall()
    conn.close()

    if not rows:
        print("Видео пока нет.")
        return
    print("\n--- Все видео ---")
    for r in rows:
        print(f"[ID: {r['id']}] {r['title']} | Просмотров: {r['views']} | Загружено: {r['upload_date']}")


# ============================================================
# Алгоритм 4: Просмотр видео (генерация HTML с Video.js)
# ============================================================
def watch_video(video_id):
    """Открыть видео в браузере через локальный HTTP-сервер."""
    conn = get_connection()
    cur = conn.cursor()
    cur.execute("SELECT * FROM videos WHERE id = ?", (video_id,))
    video = cur.fetchone()
    conn.close()

    if video is None:
        print("[Ошибка] Видео не найдено")
        return

    # Инкрементируем счётчик просмотров
    conn = get_connection()
    conn.execute("UPDATE videos SET views = views + 1 WHERE id = ?", (video_id,))
    conn.commit()
    conn.close()

    # Запускаем локальный HTTP-сервер в фоне
    port = 8765
    server = HTTPServer(("127.0.0.1", port), SimpleHTTPRequestHandler)
    thread = threading.Thread(target=server.serve_forever, daemon=True)
    thread.start()

    # Генерируем HTML
    html = f"""<!DOCTYPE html>
<html lang="ru"><head><meta charset="utf-8">
<title>{video['title']}</title>
<link href="https://vjs.zencdn.net/8.10.0/video-js.css" rel="stylesheet">
<style>body {{ font-family: sans-serif; max-width: 960px; margin: 40px auto; padding: 0 20px; }}</style>
</head><body>
<h1>{video['title']}</h1>
<video id="player" class="video-js vjs-default-skin" controls width="960" height="540">
  <source src="http://127.0.0.1:{port}/{os.path.relpath(video['file_path'], BASE_DIR).replace(os.sep, '/')}" type="video/mp4">
</video>
<p>{video['description'] or ''}</p>
<p><small>Просмотров: {video['views'] + 1}</small></p>
<script src="https://vjs.zencdn.net/8.10.0/video.min.js"></script>
</body></html>"""

    page_path = os.path.join(BASE_DIR, "player.html")
    with open(page_path, "w", encoding="utf-8") as f:
        f.write(html)

    try:
        webbrowser.open(f"file:///{os.path.abspath(page_path).replace(os.sep, '/')}")
    except Exception as e:
        print(f"[Предупреждение] Не удалось открыть браузер автоматически: {e}")
        print(f"Откройте вручную: file:///{os.path.abspath(page_path)}")

    print(f"Просмотр видео ID {video_id}. Нажмите Enter в консоли, чтобы остановить сервер.")
    input()
    server.shutdown()


# ============================================================
# Алгоритм 5: Добавление комментария
# ============================================================
def add_comment(video_id, user_id, text):
    conn = get_connection()
    cur = conn.cursor()

    if cur.execute("SELECT 1 FROM users WHERE id = ?", (user_id,)).fetchone() is None:
        print(f"[Ошибка] Пользователь с ID {user_id} не найден")
        conn.close()
        return
    if cur.execute("SELECT 1 FROM videos WHERE id = ?", (video_id,)).fetchone() is None:
        print(f"[Ошибка] Видео с ID {video_id} не существует")
        conn.close()
        return

    cur.execute("""
        INSERT INTO comments (video_id, user_id, text, created_at)
        VALUES (?, ?, ?, ?)
    """, (video_id, user_id, text, datetime.datetime.now().strftime("%Y-%m-%d %H:%M")))
    conn.commit()
    conn.close()
    print(f"[Успех] Комментарий добавлен к видео ID {video_id}")


# ============================================================
# Главное меню
# ============================================================
def main():
    init_db()
    current_user = None

    print("=== Добро пожаловать в VideoHost Prototype ===")
    conn = get_connection()
    users = conn.execute("SELECT id, username FROM users").fetchall()
    conn.close()

    print("Выберите пользователя для входа:")
    for u in users:
        print(f"  {u['id']}. {u['username']}")

    try:
        user_choice = int(input("Ваш выбор (ID): "))
    except ValueError:
        print("[Ошибка] Введён нечисловой идентификатор.")
        return

    conn = get_connection()
    current_user = conn.execute("SELECT * FROM users WHERE id = ?", (user_choice,)).fetchone()
    conn.close()

    if current_user is None:
        print("[Ошибка] Пользователь не найден.")
        return

    print(f"\nВы вошли как: {current_user['username']}\n")

    while True:
        print("--- МЕНЮ ---")
        print("1. Загрузить новое видео")
        print("2. Список всех видео")
        print("3. Найти видео")
        print("4. Смотреть видео")
        print("5. Оставить комментарий")
        print("0. Выйти")

        choice = input("Выберите действие: ").strip()

        if choice == '1':
            title = input("Название видео: ").strip()
            desc = input("Описание: ").strip()
            conn = get_connection()
            cats = conn.execute("SELECT id, name FROM categories").fetchall()
            conn.close()
            print("Категории:", ", ".join(f"{c['id']}.{c['name']}" for c in cats))
            try:
                cat_id = int(input("ID категории: "))
            except ValueError:
                print("[Ошибка] Неверный ID категории")
                continue
            file_path = input("Путь к видеофайлу: ").strip()
            upload_video(file_path, title, desc, cat_id, current_user['id'])

        elif choice == '2':
            list_all_videos()

        elif choice == '3':
            kw = input("Ключевое слово: ").strip()
            page_input = input("Номер страницы (Enter = 1): ").strip()
            try:
                page = int(page_input) if page_input else 1
            except ValueError:
                print("[Ошибка] Неверный номер страницы, используется 1")
                page = 1
            search_videos(kw, page)

        elif choice == '4':
            try:
                vid_id = int(input("ID видео для просмотра: "))
            except ValueError:
                print("[Ошибка] Неверный ID")
                continue
            watch_video(vid_id)

        elif choice == '5':
            try:
                vid_id = int(input("ID видео: "))
            except ValueError:
                print("[Ошибка] Неверный ID")
                continue
            text = input("Текст комментария: ").strip()
            if not text:
                print("[Ошибка] Комментарий не может быть пустым")
                continue
            add_comment(vid_id, current_user['id'], text)

        elif choice == '0':
            print("До свидания!")
            break

        else:
            print("Неверный выбор, попробуйте снова.")


if __name__ == "__main__":
    main()