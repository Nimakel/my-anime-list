package com.animelist.dto.request;

import com.animelist.lib.FieldsValueMatch;
import com.animelist.lib.ValidLogin;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import lombok.Getter;
import lombok.Setter;

@FieldsValueMatch(
        field = "password",
        fieldMatch = "repeatPassword",
        message = "Пароли не совпадают."
)
@Getter
@Setter
public class UserRequestDto {
    @ValidLogin
    private String login;
    @NotNull
    @Size(min = 8, max = 40, message = "Пароль: от 8 до 40 символов.")
    private String password;
    private String repeatPassword;

    /** BCrypt accepts at most 72 bytes, and a Cyrillic letter takes two. */
    @AssertTrue(message = "Пароль слишком длинный. Сократите его или используйте латиницу.")
    public boolean isPasswordEncodable() {
        return isEncodable(password);
    }

    static boolean isEncodable(String password) {
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
