package com.animelist.dto.request;

import com.animelist.model.Hero;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class HeroForm extends NameForm {
    @Size(max = 5000, message = "Описание: не больше 5000 символов.")
    private String description;
    private Hero.LifeStatus lifeStatus;
}
