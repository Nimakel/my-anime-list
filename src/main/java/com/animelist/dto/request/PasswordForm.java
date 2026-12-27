package com.animelist.dto.request;

import com.animelist.lib.FieldsValueMatch;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@FieldsValueMatch(
        field = "newPassword",
        fieldMatch = "repeatPassword",
        message = "Новый пароль и подтверждение не совпадают."
)
@Getter
@Setter
public class PasswordForm {
    @NotNull
    private String oldPassword;
    @NotNull
    @Size(min = 8, max = 40, message = "Новый пароль: от 8 до 40 символов.")
    private String newPassword;
    private String repeatPassword;

    @AssertTrue(message = "Пароль слишком длинный. Сократите его или используйте латиницу.")
    public boolean isPasswordEncodable() {
        return UserRequestDto.isEncodable(newPassword);
    }
}
