import datetime

# Имитация реляционной базы данных через словари и списки
users_db = [
    {"id": 1, "username": "Администратор"},
    {"id": 2, "username": "Тестовый_Пользователь"}
]

categories_db = [
    {"id": 1, "name": "Образование"},
    {"id": 2, "name": "Развлечения"},
    {"id": 3, "name": "Технологии"}
]

videos_db = [
    {"id": 1, "title": "Урок Python для начинающих", "description": "Основы синтаксиса", "category_id": 1, "user_id": 1,
     "views": 1500, "upload_date": "2026-10-01"},
    {"id": 2, "title": "Смешные коты 2026", "description": "Подборка приколов", "category_id": 2, "user_id": 2,
     "views": 5000, "upload_date": "2026-10-15"},
    {"id": 3, "title": "Обзор нового видеохостинга", "description": "Анализ рынка", "category_id": 3, "user_id": 1,
     "views": 300, "upload_date": "2026-10-20"}
]

comments_db = []


# Алгоритм 1: Добавление видео
def add_video(title, description, category_id, user_id):
    new_video = {
        "id": len(videos_db) + 1,
        "title": title,
        "description": description,
        "category_id": category_id,
        "user_id": user_id,
        "views": 0,
        "upload_date": datetime.date.today().isoformat()
    }
    videos_db.append(new_video)
    print(f"[Успех] Видео '{title}' добавлено")


# Алгоритм 2: Поиск с ранжированием и постраничного вывода
def search_videos(keyword, page=1, per_page=5):
    # 1. Фильтрация (Временная сложность O(N))
    results = []
    keyword_lower = keyword.lower()
    for video in videos_db:
        if keyword_lower in video["title"].lower() or keyword_lower in video["description"].lower():
            results.append(video)

    if not results:
        print("По вашему запросу ничего не найдено.")
        return

    # 2. Ранжирование по просмотрам (Временная сложность O(M log M))
    results.sort(key=lambda x: x["views"], reverse=True)

    # 3. Постраничный вывод (Временная сложность O(1))
    start_index = (page - 1) * per_page
    end_index = start_index + per_page
    page_results = results[start_index:end_index]

    print(f"\n--- Результаты поиска (Страница {page}) ---")
    for v in page_results:
        print(f"[ID: {v['id']}] {v['title']} | Просмотров: {v['views']} | Категория ID: {v['category_id']}")
    print(f"Всего найдено: {len(results)} видео.")


# Алгоритм 3: Добавление комментария
def add_comment(video_id, user_id, text):
    # Проверка существования видео
    video_exists = any(v["id"] == video_id for v in videos_db)
    if not video_exists:
        print("[Ошибка] Видео с таким ID не существует.")
        return

    new_comment = {
        "id": len(comments_db) + 1,
        "video_id": video_id,
        "user_id": user_id,
        "text": text,
        "created_at": datetime.datetime.now().strftime("%Y-%m-%d %H:%M")
    }
    comments_db.append(new_comment)
    print(f"[Успех] Комментарий добавлен к видео. ID {video_id}")


# Главное меню программы
def main():
    current_user = None

    print("Добро пожаловать")
    print("Выберите пользователя для входа:")
    for user in users_db:
        print(f"{user['id']}. {user['username']}")

    try:
        user_choice = int(input("Ваш выбор (ID): "))
        current_user = next((u for u in users_db if u["id"] == user_choice), None)
    except ValueError:
        print("Ошибка ввода. Завершение работы.")
        return

    if not current_user:
        print("Пользователь не найден.")
        return

    print(f"\nВы вошли как: {current_user['username']}")

    while True:
        print("\n--- МЕНЮ ---")
        print("1. Загрузить новое видео")
        print("2. Найти видео (поиск)")
        print("3. Оставить комментарий")
        print("0. Выйти")

        choice = input("Выберите действие: ")

        if choice == '1':
            title = input("Введите название видео: ")
            desc = input("Введите описание: ")
            print("Доступные категории:", [c['name'] for c in categories_db])
            cat_id = int(input("Введите ID категории: "))
            add_video(title, desc, cat_id, current_user["id"])

        elif choice == '2':
            kw = input("Введите ключевое слово для поиска: ")
            try:
                page = int(input("Введите номер страницы (по умолчанию 1): ") or 1)
            except ValueError:
                page = 1
            search_videos(kw, page)

        elif choice == '3':
            vid_id = int(input("Введите ID видео для комментария: "))
            text = input("Текст комментария: ")
            add_comment(vid_id, current_user["id"], text)

        elif choice == '0':
            print("Выход из системы.")
            break
        else:
            print("Неверный выбор, попробуйте снова.")


if __name__ == "__main__":
    main()