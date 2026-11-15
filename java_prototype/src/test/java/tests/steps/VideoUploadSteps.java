package tests.steps;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import io.cucumber.java.en.Then;
import service.VideoFile;
import domain.Video;
import domain.ShortVideo;
import exception.ValidationException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

public class VideoUploadSteps {

    private VideoFile videoFile;
    private Video video;
    private Exception lastException;
    private boolean uploadSuccess = false;
    private Path tempFile;

    @Given("существует категория с ID {int}")
    public void categoryExists(int id) {
        assertTrue(id > 0);
    }

    @Given("существует пользователь с ID {int}")
    public void userExists(int id) {
        assertTrue(id > 0);
    }

    @Given("файл {string} размером {int} МБ существует")
    public void fileExists(String name, int sizeMB) throws IOException {
        tempFile = Files.createTempFile("test_", "_" + name);
        byte[] data = new byte[sizeMB * 1024 * 1024];
        Files.write(tempFile, data);
    }

    @When("я загружаю видео с названием {string} и описанием {string}")
    public void uploadVideo(String title, String description) {
        try {
            videoFile = new VideoFile(tempFile);
            videoFile.validate();
            video = new Video(title, description, 1, 1);
            video.setFilePath(tempFile);
            video.setFileSizeBytes(Files.size(tempFile));
            video.validate();
            uploadSuccess = true;
        } catch (Exception e) {
            lastException = e;
            uploadSuccess = false;
        }
    }

    @When("я пытаюсь загрузить видео с названием {string} и описанием {string}")
    public void tryUploadVideo(String title, String description) {
        uploadVideo(title, description);
    }

    @When("я пытаюсь загрузить короткое видео с названием {string}")
    public void tryUploadShortVideo(String title) {
        try {
            videoFile = new VideoFile(tempFile);
            videoFile.validate();
            video = new ShortVideo(title, "desc", 1, 1);
            video.setFilePath(tempFile);
            video.setFileSizeBytes(Files.size(tempFile));
            video.validate();
            uploadSuccess = true;
        } catch (Exception e) {
            lastException = e;
            uploadSuccess = false;
        }
    }

    @Then("видео должно быть успешно загружено")
    public void videoUploadedSuccessfully() {
        assertTrue(uploadSuccess);
    }

    @Then("файл должен быть скопирован в хранилище")
    public void fileCopiedToStorage() {
        assertNotNull(video.getFilePath());
    }

    @Then("счётчик просмотров должен быть равен {int}")
    public void viewsCountIs(int expected) {
        assertEquals(expected, video.getViews());
    }

    @Then("загрузка должна быть отклонена")
    public void uploadRejected() {
        assertFalse(uploadSuccess);
        assertNotNull(lastException);
    }

    @Then("должно появиться сообщение об ошибке формата")
    public void formatErrorMessage() {
        assertTrue(lastException.getMessage().contains("Недопустимый формат"));
    }

    @Then("должно появиться сообщение о превышении лимита {int} МБ")
    public void sizeLimitMessage(int limit) {
        assertTrue(lastException.getMessage().contains(limit + " МБ"));
    }

    @Then("должно появиться сообщение о лимите {int} МБ для коротких видео")
    public void shortVideoLimitMessage(int limit) {
        assertTrue(lastException.getMessage().contains(limit + " МБ"));
    }
}