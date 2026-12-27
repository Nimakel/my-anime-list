package com.animelist.dto.request;

import com.animelist.model.AnimeHero;
import com.animelist.model.Hero;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Data
@EqualsAndHashCode(callSuper = true)
public class HeroForm extends NameForm {
    @Size(max = 5000, message = "Описание: не больше 5000 символов.")
    private String description;
    private Hero.LifeStatus lifeStatus;
    /** IDs of titles. */
    private Map<AnimeHero.HeroRole, List<Long>> works = new EnumMap<>(AnimeHero.HeroRole.class);
}
