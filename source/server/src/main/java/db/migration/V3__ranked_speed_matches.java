package db.migration;

import java.sql.SQLException;
import java.util.Locale;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

/** Preserve existing matches while allowing both game modes to use the shared Elo. */
public class V3__ranked_speed_matches extends BaseJavaMigration {
    @Override public void migrate(Context context) throws Exception {
        var connection = context.getConnection();
        String legacyConstraint = null;
        // V1 used an unnamed CHECK; resolve its actual name instead of assuming MySQL's numbering.
        try (var statement = connection.prepareStatement("""
                SELECT tc.CONSTRAINT_NAME, cc.CHECK_CLAUSE
                FROM information_schema.TABLE_CONSTRAINTS tc
                JOIN information_schema.CHECK_CONSTRAINTS cc
                  ON cc.CONSTRAINT_SCHEMA = tc.CONSTRAINT_SCHEMA
                 AND cc.CONSTRAINT_NAME = tc.CONSTRAINT_NAME
                WHERE tc.CONSTRAINT_SCHEMA = DATABASE()
                  AND tc.TABLE_NAME = 'tran_dau' AND tc.CONSTRAINT_TYPE = 'CHECK'
                """); var rows = statement.executeQuery()) {
            while (rows.next()) {
                String clause = rows.getString(2).toUpperCase(Locale.ROOT).replace("\\'", "'")
                        .replaceAll("_(UTF8MB4|UTF8MB3|UTF8|LATIN1)(?=')", "")
                        .replaceAll("[`\\s()]", "");
                if ("LOAI_TRAN='THUONG'ORCHE_DO='CLASSIC'".equals(clause)) {
                    if (legacyConstraint != null) throw new SQLException("Multiple legacy match-mode constraints found");
                    legacyConstraint = rows.getString(1);
                }
            }
        }
        if (legacyConstraint == null) throw new SQLException("Cannot locate the V1 match-mode constraint on tran_dau");
        try (var statement = connection.createStatement()) {
            statement.execute("ALTER TABLE tran_dau DROP CHECK `" + legacyConstraint.replace("`", "``") + "`, "
                    + "ADD CONSTRAINT ck_tournament_classic CHECK (loai_tran <> 'GIAI_DAU' OR che_do = 'CLASSIC'), "
                    + "ADD CONSTRAINT ck_ranked_without_private_room CHECK (loai_tran <> 'XEP_HANG' OR ma_phong IS NULL)");
        }
    }
}
