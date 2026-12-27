package com.animelist.migration;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * Pictures from Wikimedia Commons for people and studios of the starting catalogue. The files
 * and their lists are in resources. Pictures uploaded by administrators stay.
 */
@Component
public class V15__Photos_and_logos extends BaseJavaMigration {
    private static final String INSERT = """
            WITH owner AS (
                SELECT id FROM %1$s WHERE name = ? AND image_id IS NULL
            ), image AS (
                INSERT INTO images (content_type, data, source, created_at)
                SELECT ?, ?, ?, now() FROM owner RETURNING id
            )
            UPDATE %1$s SET image_id = image.id FROM image, owner
            WHERE %1$s.id = owner.id
            """;

    @Override
    public void migrate(Context context) throws SQLException, IOException {
        addPictures(context.getConnection(), "authors", "people/");
        addPictures(context.getConnection(), "studios", "studios/");
    }

    /** Each line of the list is a name, a file and the source, separated by tabs. */
    private void addPictures(Connection connection, String table, String folder)
            throws SQLException, IOException {
        try (PreparedStatement insert = connection.prepareStatement(INSERT.formatted(table))) {
            for (String line : new ClassPathResource(folder + "list.tsv")
                    .getContentAsString(StandardCharsets.UTF_8).lines().toList()) {
                String[] picture = line.split("\t");
                insert.setString(1, picture[0]);
                insert.setString(2, picture[1].endsWith(".png") ? "image/png" : "image/jpeg");
                insert.setBytes(3,
                        new ClassPathResource(folder + picture[1]).getContentAsByteArray());
                insert.setString(4, picture[2]);
                insert.executeUpdate();
            }
        }
    }
}
