package com.animelist.dto.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Data;

/**
 * The administrator's form for a person or a studio.
 */
@Data
public class NameForm {
    @NotBlank(message = "Укажите имя или название.")
    @Size(max = 255, message = "Имя или название: не больше 255 символов.")
    private String name;
    /** One per line. */
    private String aliases;
    /** The administrator has seen the similar records and says this one is different. */
    private boolean different;
    /** The form had the lists of titles, so titles missing from them have to be unlinked. */
    private boolean withWorks;

    public List<String> aliasList() {
        return aliases == null ? List.of() : aliases.lines().map(String::strip)
                .filter(alias -> !alias.isEmpty() && !alias.equals(name)).distinct().toList();
    }

    @AssertTrue(message = "Другое написание: не больше 255 символов в строке.")
    public boolean isAliasesShort() {
        return aliasList().stream().allMatch(alias -> alias.length() <= 255);
    }
}
