import os
import pytest
import videohost
from io import StringIO
from contextlib import redirect_stdout


class TestValidateVideoFile:
    """Тесты валидации видеофайлов."""

    def test_valid_mp4_file(self, tmp_path):
        """Валидный MP4 файл должен пройти проверку."""
        video_file = tmp_path / "test.mp4"
        video_file.write_bytes(b"\x00" * 1024)  # 1 КБ

        ok, message = videohost.validate_video_file(str(video_file))
        assert ok is True
        assert message == "OK"

    def test_invalid_extension(self, tmp_path):
        """Файл с недопустимым расширением должен быть отклонён."""
        txt_file = tmp_path / "test.txt"
        txt_file.write_text("not a video")

        ok, message = videohost.validate_video_file(str(txt_file))
        assert ok is False
        assert "Недопустимый формат" in message

    def test_empty_file(self, tmp_path):
        """Пустой файл должен быть отклонён."""
        empty = tmp_path / "empty.mp4"
        empty.write_bytes(b"")

        ok, message = videohost.validate_video_file(str(empty))
        assert ok is False
        assert "Файл пуст" in message


class TestUploadAndSearch:
    """Тесты загрузки и поиска видео."""

    def test_upload_and_find_video(self, tmp_path):
        """Проверка, что загруженное видео находится через поиск."""
        video_file = tmp_path / "lesson.mp4"
        video_file.write_bytes(b"\x00" * 1024)

        video_id = videohost.upload_video(str(video_file), "Python Lesson", "Description", 1, 1)

        assert video_id is not None, "Видео не загрузилось!"
        assert video_id > 0

        captured_output = StringIO()
        with redirect_stdout(captured_output):
            videohost.search_videos("python", 1)

        output = captured_output.getvalue()

        assert "Python Lesson" in output
        assert "страница 1 из 1" in output

    def test_search_not_found(self):
        """Поиск по несуществующему слову."""
        captured_output = StringIO()
        with redirect_stdout(captured_output):
            videohost.search_videos("nonexistent", 1)

        output = captured_output.getvalue()
        assert "ничего не найдено" in output

    def test_search_pagination(self, tmp_path):
        """Тест пагинации при поиске."""
        conn = videohost.get_connection()
        conn.execute("DELETE FROM videos")
        conn.commit()
        conn.close()
        for i in range(6):
            video_file = tmp_path / f"video{i}.mp4"
            video_file.write_bytes(b"\x00" * 1024)
            videohost.upload_video(str(video_file), f"Video {i}", "Description", 1, 1)
        captured_output = StringIO()
        with redirect_stdout(captured_output):
            videohost.search_videos("Video", 1)

        output = captured_output.getvalue()
        assert "страница 1 из 2" in output


class TestDeleteVideo:
    """Тесты удаления видео."""

    def test_delete_video(self, tmp_path):
        """Тест удаления видео."""
        video_file = tmp_path / "to_delete.mp4"
        video_file.write_bytes(b"\x00" * 1024)

        video_id = videohost.upload_video(str(video_file), "Delete Me", "Description", 1, 1)
        assert video_id is not None

        videohost.delete_video(video_id)

        conn = videohost.get_connection()
        cur = conn.cursor()
        cur.execute("SELECT COUNT(*) FROM videos WHERE id = ?", (video_id,))
        count = cur.fetchone()[0]
        conn.close()

        assert count == 0

    def test_delete_nonexistent_video(self):
        """Удаление несуществующего видео должно вывести ошибку."""
        captured_output = StringIO()
        with redirect_stdout(captured_output):
            videohost.delete_video(999)

        output = captured_output.getvalue()
        assert "не найдено" in output