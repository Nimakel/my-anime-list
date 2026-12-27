package com.animelist;

import static org.assertj.core.api.Assertions.assertThat;

import com.animelist.lib.NameMatcher;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class NameMatcherTests {
    @ParameterizedTest
    @CsvSource({"Итати Утиха,Итачи Учиха", "Итати Утиха,Uchiha Itachi", "Наоко Ямада,Наока Ямада",
            "Дзюнъити Сато,Junichi Satō", "Синдзи Симбо,Шинджи Шинбо", "Pierrot,Studio Pierrot"})
    void spellingsOfOneNameAreSimilar(String a, String b) {
        assertThat(NameMatcher.isSimilar(a, b)).isTrue();
    }

    @ParameterizedTest
    @CsvSource({"Наоко Ямада,Наоко Такэути", "LiSA,Lia", "Bones,Bones Film", "武内直子,山田尚子"})
    void differentNamesAreNotSimilar(String a, String b) {
        assertThat(NameMatcher.isSimilar(a, b)).isFalse();
    }
}
