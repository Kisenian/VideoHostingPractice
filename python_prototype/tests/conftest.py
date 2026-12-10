import os
import sys
import tempfile
import pytest

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

import videohost


@pytest.fixture
def temp_storage(tmp_path):
    """Создаёт временную папку storage для тестов."""
    storage_dir = tmp_path / "storage"
    storage_dir.mkdir()
    return storage_dir


@pytest.fixture
def test_db(tmp_path):
    """Создаёт тестовую базу данных в памяти."""
    db_path = tmp_path / "test.db"
    videohost.DB_PATH = str(db_path)
    videohost.init_db()
    return db_path


@pytest.fixture
def sample_video_file(tmp_path):
    """Создаёт тестовый видеофайл."""
    video_file = tmp_path / "test.mp4"
    video_file.write_bytes(b"\x00" * 1024)  # 1 КБ
    return str(video_file)


@pytest.fixture
def invalid_file(tmp_path):
    """Создаёт файл с недопустимым расширением."""
    txt_file = tmp_path / "test.txt"
    txt_file.write_text("not a video")
    return str(txt_file)


@pytest.fixture
def empty_file(tmp_path):
    """Создаёт пустой файл."""
    empty = tmp_path / "empty.mp4"
    empty.write_bytes(b"")
    return str(empty)