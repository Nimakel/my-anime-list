package com.animelist.dto.request;

import com.animelist.model.Review;
import java.io.Serializable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ReviewForm implements Serializable {
    private Review.ReviewType type;
    private String title;
    private String text;
    private boolean spoiler;

    public ReviewForm(Review review) {
        type = review.getType();
        title = review.getTitle();
        text = review.getText();
        spoiler = review.isSpoiler();
    }
}
