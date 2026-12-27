package com.animelist.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;

/**
 * People and studios are IDs of existing records.
 */
@Data
public class NewsForm {
    @NotBlank(message = "Укажите заголовок.")
    @Size(max = 255, message = "Заголовок: не больше 255 символов.")
    private String title;
    @NotBlank(message = "Напишите текст.")
    @Size(max = 20000, message = "Текст: не больше 20 000 символов.")
    private String text;
    private boolean published;
    private List<Long> people = new ArrayList<>();
    private List<Long> studios = new ArrayList<>();
}
