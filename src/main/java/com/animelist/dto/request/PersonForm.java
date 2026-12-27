package com.animelist.dto.request;

import com.animelist.model.AnimeAuthor;
import com.animelist.model.PartialDate;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.time.DateTimeException;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class PersonForm extends NameForm {
    @Size(max = 5000, message = "Описание: не больше 5000 символов.")
    private String description;
    /** Null means the most frequent job. */
    private AnimeAuthor.Job mainJob;
    private String birthDate;
    private String deathDate;
    @Min(value = 1800, message = "Годы активности: от 1800 до 2100.")
    @Max(value = 2100, message = "Годы активности: от 1800 до 2100.")
    private Integer activeFrom;
    @Min(value = 1800, message = "Годы активности: от 1800 до 2100.")
    @Max(value = 2100, message = "Годы активности: от 1800 до 2100.")
    private Integer activeTo;
    /** IDs of titles. */
    private Map<AnimeAuthor.Job, List<Long>> works = new EnumMap<>(AnimeAuthor.Job.class);

    public PartialDate parsedBirthDate() {
        return parse(birthDate);
    }

    public PartialDate parsedDeathDate() {
        return parse(deathDate);
    }

    @AssertTrue(message = "Дату пишите так: 28.11.1984, 11.1984 или 1984.")
    public boolean isDatesReadable() {
        try {
            parsedBirthDate();
            parsedDeathDate();
            return true;
        } catch (DateTimeException e) {
            return false;
        }
    }

    @AssertTrue(message = "Дата смерти не может быть раньше даты рождения.")
    public boolean isDatesInOrder() {
        return !isDatesReadable() || parsedBirthDate() == null || parsedDeathDate() == null
                || !parsedDeathDate().isDefinitelyBefore(parsedBirthDate());
    }

    @AssertTrue(message = "Конец активности не может быть раньше начала.")
    public boolean isActivityInOrder() {
        return activeFrom == null || activeTo == null || activeFrom <= activeTo;
    }

    private PartialDate parse(String text) {
        return text == null || text.isBlank() ? null : PartialDate.parse(text);
    }
}
