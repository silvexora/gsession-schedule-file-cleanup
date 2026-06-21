package jp.groupsession.v2.sfc;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SfcPhysicalDeleteService {

    public SfcPhysicalDeleteResult execute(
            Connection con,
            int keepDays,
            int userSid,
            boolean includeNormal,
            boolean includeExdata,
            String appRootPath)
    throws Exception {

        SfcAttachmentCleanupService cleanupService = new SfcAttachmentCleanupService();
        List<SfcAttachmentTargetModel> targets =
            cleanupService.preview(con, keepDays, includeNormal, includeExdata);

        Set<Long> targetBinSids = new HashSet<Long>();
        for (SfcAttachmentTargetModel target : targets) {
            targetBinSids.add(Long.valueOf(target.getBinSid()));
        }

        boolean autoCommit = con.getAutoCommit();
        List<SfcPhysicalDeleteTargetModel> physicalTargets;
        int linkDeleteCount;
        int exdataLinkDeleteCount;
        int binDeleteCount;
        int targetCount;

        con.setAutoCommit(false);
        try {
            SfcAttachmentCleanupDao dao = new SfcAttachmentCleanupDao(con);
            if (targets.isEmpty()) {
                linkDeleteCount = 0;
                exdataLinkDeleteCount = 0;
                binDeleteCount = 0;
                physicalTargets = dao.selectPendingPhysicalDeleteTargets();
                targetCount = physicalTargets.size();
            } else {
                linkDeleteCount = dao.deleteNormalLinks(targets);
                exdataLinkDeleteCount = dao.deleteExdataLinks(targets);
                binDeleteCount = dao.logicalDeleteBins(targets, userSid);
                physicalTargets = dao.selectPhysicalDeleteTargets(targetBinSids);
                dao.insertPhysicalCandidates(physicalTargets, userSid);
                targetCount = targets.size();
            }
            con.commit();
        } catch (SQLException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(autoCommit);
        }

        MoveResult moveResult = moveFiles(appRootPath, physicalTargets);
        removeMovedCandidates(con, moveResult.movedBinSids__);
        return new SfcPhysicalDeleteResult(
            targetCount,
            linkDeleteCount,
            exdataLinkDeleteCount,
            binDeleteCount,
            moveResult.movedCount__,
            moveResult.movedSize__,
            moveResult.backupDir__);
    }

    private void removeMovedCandidates(Connection con, Set<Long> movedBinSids)
    throws SQLException {
        if (movedBinSids.isEmpty()) {
            return;
        }
        boolean autoCommit = con.getAutoCommit();
        con.setAutoCommit(false);
        try {
            SfcAttachmentCleanupDao dao = new SfcAttachmentCleanupDao(con);
            dao.deletePhysicalCandidates(movedBinSids);
            con.commit();
        } catch (SQLException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(autoCommit);
        }
    }

    private MoveResult moveFiles(
            String appRootPath,
            List<SfcPhysicalDeleteTargetModel> targets)
    throws Exception {
        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        File backupDir = new File(appRootPath,
            "WEB-INF/sfc_physical_delete/" + timestamp);
        File backupFilesDir = new File(backupDir, "files");
        if (!backupFilesDir.mkdirs() && !backupFilesDir.isDirectory()) {
            throw new IllegalStateException("Failed to create backup dir: " + backupFilesDir);
        }

        File manifest = new File(backupDir, "restore_manifest.csv");
        File restoreScript = new File(backupDir, "restore.ps1");
        int movedCount = 0;
        long movedSize = 0;
        Set<Long> movedBinSids = new HashSet<Long>();

        try (BufferedWriter log = new BufferedWriter(new OutputStreamWriter(
                    new FileOutputStream(manifest), "UTF-8"));
                BufferedWriter script = new BufferedWriter(new OutputStreamWriter(
                    new FileOutputStream(restoreScript), "UTF-8"))) {

            log.write("moved_at,bin_sid,file_name,file_size,original_path,backup_path");
            log.newLine();
            script.write("$ErrorActionPreference = \"Stop\"");
            script.newLine();

            for (SfcPhysicalDeleteTargetModel target : targets) {
                File originalFile = getOriginalFile(appRootPath, target.getFilePath());
                if (!isSafeOriginalFile(appRootPath, originalFile)
                        || !originalFile.exists()
                        || !originalFile.isFile()) {
                    continue;
                }

                File backupFile = new File(backupFilesDir, String.valueOf(target.getBinSid()));
                Files.move(
                    originalFile.toPath(),
                    backupFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING);
                movedCount++;
                movedSize += target.getFileSize();
                movedBinSids.add(Long.valueOf(target.getBinSid()));

                log.write(csv(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date())));
                log.write(",");
                log.write(csv(target.getBinSid()));
                log.write(",");
                log.write(csv(target.getFileName()));
                log.write(",");
                log.write(csv(target.getFileSize()));
                log.write(",");
                log.write(csv(originalFile.getAbsolutePath()));
                log.write(",");
                log.write(csv(backupFile.getAbsolutePath()));
                log.newLine();

                File parentDir = originalFile.getParentFile();
                script.write("New-Item -ItemType Directory -Force -LiteralPath "
                    + psQuote(parentDir.getAbsolutePath()) + " | Out-Null");
                script.newLine();
                script.write("Move-Item -LiteralPath " + psQuote(backupFile.getAbsolutePath())
                    + " -Destination " + psQuote(originalFile.getAbsolutePath())
                    + " -Force");
                script.newLine();
            }
        }

        MoveResult result = new MoveResult();
        result.movedCount__ = movedCount;
        result.movedSize__ = movedSize;
        result.backupDir__ = backupDir.getAbsolutePath();
        result.movedBinSids__ = movedBinSids;
        return result;
    }

    private File getOriginalFile(String appRootPath, String filePath) {
        String normalizedPath = filePath.replace('/', File.separatorChar);
        return new File(new File(appRootPath, "WEB-INF/file"), normalizedPath);
    }

    private boolean isSafeOriginalFile(String appRootPath, File file) throws Exception {
        File fileRoot = new File(appRootPath, "WEB-INF/file").getCanonicalFile();
        File canonicalFile = file.getCanonicalFile();
        return canonicalFile.getPath().startsWith(fileRoot.getPath() + File.separator);
    }

    private String csv(Object value) {
        String text = value == null ? "" : String.valueOf(value);
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }

    private String psQuote(String value) {
        return "'" + value.replace("'", "''") + "'";
    }

    private static class MoveResult {
        private int movedCount__;
        private long movedSize__;
        private String backupDir__;
        private Set<Long> movedBinSids__ = new HashSet<Long>();
    }

    public static class SfcPhysicalDeleteResult {
        private final int targetCount__;
        private final int linkDeleteCount__;
        private final int exdataLinkDeleteCount__;
        private final int binDeleteCount__;
        private final int movedCount__;
        private final long movedSize__;
        private final String backupDir__;

        public SfcPhysicalDeleteResult(
                int targetCount,
                int linkDeleteCount,
                int exdataLinkDeleteCount,
                int binDeleteCount,
                int movedCount,
                long movedSize,
                String backupDir) {
            targetCount__ = targetCount;
            linkDeleteCount__ = linkDeleteCount;
            exdataLinkDeleteCount__ = exdataLinkDeleteCount;
            binDeleteCount__ = binDeleteCount;
            movedCount__ = movedCount;
            movedSize__ = movedSize;
            backupDir__ = backupDir;
        }

        public int getTargetCount() {
            return targetCount__;
        }

        public int getLinkDeleteCount() {
            return linkDeleteCount__;
        }

        public int getExdataLinkDeleteCount() {
            return exdataLinkDeleteCount__;
        }

        public int getBinDeleteCount() {
            return binDeleteCount__;
        }

        public int getMovedCount() {
            return movedCount__;
        }

        public long getMovedSize() {
            return movedSize__;
        }

        public String getBackupDir() {
            return backupDir__;
        }
    }
}
