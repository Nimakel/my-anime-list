package com.animelist.dto.request;

import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

/**
 * What an administrator can set right when adding a record. For an existing record
 * the same things are changed by separate forms.
 */
@Data
public class RecordExtras {
    private MultipartFile file;
    /** Where the picture comes from. */
    private String source;
    /** The key of a picture sent earlier, when the form came back with a mistake. */
    private String draft;
    private boolean hidden;
}
