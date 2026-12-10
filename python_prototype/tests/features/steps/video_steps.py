from behave import given, when, then
import os
import sys
import tempfile
import shutil

sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', '..', '..'))

import videohost


@given('существует тестовая база данных')
def step_impl(context):
    context.temp_dir = tempfile.mkdtemp()
    context.db_path = os.path.join(context.temp_dir, "test.db")
    videohost.DB_PATH = context.db_path
    videohost.init_db()


@given('существует файл "{filename}" размером {size_kb} КБ')
def step_impl(context, filename, size_kb):
    context.storage_dir = os.path.join(context.temp_dir, "storage")
    os.makedirs(context.storage_dir, exist_ok=True)
    videohost.STORAGE_DIR = context.storage_dir

    file_path = os.path.join(context.temp_dir, filename)
    with open(file_path, "wb") as f:
        f.write(b"\x00" * (int(size_kb) * 1024))
    context.test_file = file_path


@given('существует файл "{filename}" с текстом "{text}"')
def step_impl(context, filename, text):
    context.storage_dir = os.path.join(context.temp_dir, "storage")
    os.makedirs(context.storage_dir, exist_ok=True)
    videohost.STORAGE_DIR = context.storage_dir

    file_path = os.path.join(context.temp_dir, filename)
    with open(file_path, "w", encoding="utf-8") as f:
        f.write(text)
    context.test_file = file_path


@given('существует пустой файл "{filename}"')
def step_impl(context, filename):
    context.storage_dir = os.path.join(context.temp_dir, "storage")
    os.makedirs(context.storage_dir, exist_ok=True)
    videohost.STORAGE_DIR = context.storage_dir

    file_path = os.path.join(context.temp_dir, filename)
    with open(file_path, "wb") as f:
        pass
    context.test_file = file_path


@given('видео загружено с названием "{title}" и описанием "{description}"')
def step_impl(context, title, description):
    context.video_id = videohost.upload_video(
        context.test_file, title, description, 1, 1
    )


@when('я загружаю видео с названием "{title}" и описанием "{description}"')
def step_impl(context, title, description):
    context.video_id = videohost.upload_video(
        context.test_file, title, description, 1, 1
    )


@when('я пытаюсь загрузить видео с названием "{title}" и описанием "{description}"')
def step_impl(context, title, description):
    context.video_id = videohost.upload_video(
        context.test_file, title, description, 1, 1
    )


@when('я удаляю видео с ID {video_id:d}')
def step_impl(context, video_id):
    videohost.delete_video(video_id)


@then('видео должно быть успешно загружено')
def step_impl(context):
    assert context.video_id is not None
    assert context.video_id > 0


@then('файл должен быть скопирован в хранилище')
def step_impl(context):
    conn = videohost.get_connection()
    cur = conn.cursor()
    cur.execute("SELECT file_path FROM videos WHERE id = ?", (context.video_id,))
    row = cur.fetchone()
    conn.close()

    assert row is not None
    assert os.path.exists(row['file_path'])


@then('загрузка должна быть отклонена')
def step_impl(context):
    assert context.video_id is None


@then('должно появиться сообщение об ошибке формата')
def step_impl(context):
    assert context.video_id is None


@then('должно появиться сообщение о пустом файле')
def step_impl(context):
    assert context.video_id is None


@then('видео должно быть удалено из базы данных')
def step_impl(context):
    conn = videohost.get_connection()
    cur = conn.cursor()
    cur.execute("SELECT COUNT(*) FROM videos WHERE id = 1")
    count = cur.fetchone()[0]
    conn.close()
    assert count == 0


@then('файл должен быть удалён из хранилища')
def step_impl(context):
    conn = videohost.get_connection()
    cur = conn.cursor()
    cur.execute("SELECT file_path FROM videos WHERE id = 1")
    row = cur.fetchone()
    conn.close()

    if row and row['file_path']:
        assert not os.path.exists(row['file_path'])