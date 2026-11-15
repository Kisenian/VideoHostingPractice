package interfaces;
import domain.User;

public interface Commentable {
    void addComment(User user, String text) throws Exception;
}