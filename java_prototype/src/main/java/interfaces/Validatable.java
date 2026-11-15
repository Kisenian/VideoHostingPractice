package interfaces;
import exception.ValidationException;

public interface Validatable {
    boolean validate() throws ValidationException;
}