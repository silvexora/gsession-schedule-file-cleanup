package jp.groupsession.v2.sfc;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import jp.groupsession.v2.cmn.GSContext;
import jp.groupsession.v2.cmn.GroupSession;
import jp.groupsession.v2.cmn.ITempFileUtil;
import jp.groupsession.v2.cmn.biz.CommonBiz;
import jp.groupsession.v2.cmn.exception.TempFileException;
import jp.groupsession.v2.cmn.model.base.CmnBinfModel;

public class SfcAttachmentBackupService {

    public void writeBackupZip(
            Connection con,
            int keepDays,
            boolean includeNormal,
            boolean includeExdata,
            String appRootPath,
            OutputStream out)
    throws SQLException, IOException, TempFileException {

        SfcAttachmentCleanupService cleanupService = new SfcAttachmentCleanupService();
        List<SfcAttachmentTargetModel> targets =
            cleanupService.preview(con, keepDays, includeNormal, includeExdata);
        CommonBiz commonBiz = new CommonBiz();
        Timestamp createdAt = new Timestamp(System.currentTimeMillis());
        Timestamp borderDate = cleanupService.createBorderDate(keepDays);

        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            writeManifest(zip, targets, createdAt, keepDays, borderDate);
            Set<String> usedNames = new HashSet<String>();
            Map<Long, SfcAttachmentTargetModel> uniqueTargets =
                new HashMap<Long, SfcAttachmentTargetModel>();

            for (SfcAttachmentTargetModel target : targets) {
                Long binSid = Long.valueOf(target.getBinSid());
                if (uniqueTargets.containsKey(binSid)) {
                    continue;
                }
                uniqueTargets.put(binSid, target);
            }

            for (SfcAttachmentTargetModel target : uniqueTargets.values()) {
                CmnBinfModel binModel =
                    commonBiz.getBinInfo(con, target.getBinSid(), appRootPath);
                File file = resolveDownloadFile(binModel, appRootPath);
                if (file == null || !file.exists() || !file.isFile()) {
                    continue;
                }

                String entryName = createEntryName(target, usedNames);
                ZipEntry entry = new ZipEntry(entryName);
                zip.putNextEntry(entry);
                copyFile(file, zip);
                zip.closeEntry();
            }
        }
    }

    public CmnBinfModel getDownloadBin(
            Connection con,
            long binSid,
            String appRootPath)
    throws TempFileException {
        CommonBiz commonBiz = new CommonBiz();
        return commonBiz.getBinInfo(con, binSid, appRootPath);
    }

    public File resolveDownloadFile(CmnBinfModel binModel, String appRootPath) {
        File file = binModel.getBinFileData();
        if (file != null && file.exists() && file.isFile()) {
            return file;
        }

        ITempFileUtil tempFileUtil =
            (ITempFileUtil) GroupSession.getContext().get(GSContext.TEMP_FILE_UTIL);
        if (tempFileUtil == null) {
            return file;
        }
        return tempFileUtil.getDownloadFile(binModel, appRootPath);
    }

    private void writeManifest(
            ZipOutputStream zip,
            List<SfcAttachmentTargetModel> targets,
            Timestamp createdAt,
            int keepDays,
            Timestamp borderDate)
    throws IOException {
        ZipEntry entry = new ZipEntry("manifest.csv");
        zip.putNextEntry(entry);
        writeUtf8(zip, "backup_created_at," + csv(formatTimestamp(createdAt)) + "\r\n");
        writeUtf8(zip, "keep_days," + csv(keepDays) + "\r\n");
        writeUtf8(zip, "border_datetime," + csv(formatTimestamp(borderDate)) + "\r\n");
        writeUtf8(zip, "target_period_from," + csv(formatTimestamp(getMinTargetDate(targets))) + "\r\n");
        writeUtf8(zip, "target_period_to," + csv(formatTimestamp(getMaxTargetDate(targets))) + "\r\n");
        writeUtf8(zip, "\r\n");
        writeUtf8(zip, "schedule_sid,schedule_title,schedule_to_date,bin_sid,file_name,file_size\r\n");
        for (SfcAttachmentTargetModel target : targets) {
            writeUtf8(zip,
                csv(target.getScheduleSid())
                + "," + csv(target.getScheduleTitle())
                + "," + csv(formatTimestamp(target.getScheduleToDate()))
                + "," + csv(target.getBinSid())
                + "," + csv(target.getFileName())
                + "," + csv(target.getFileSize())
                + "\r\n");
        }
        zip.closeEntry();
    }

    private Timestamp getMinTargetDate(List<SfcAttachmentTargetModel> targets) {
        Timestamp min = null;
        for (SfcAttachmentTargetModel target : targets) {
            Timestamp date = target.getScheduleToDate();
            if (date != null && (min == null || date.before(min))) {
                min = date;
            }
        }
        return min;
    }

    private Timestamp getMaxTargetDate(List<SfcAttachmentTargetModel> targets) {
        Timestamp max = null;
        for (SfcAttachmentTargetModel target : targets) {
            Timestamp date = target.getScheduleToDate();
            if (date != null && (max == null || date.after(max))) {
                max = date;
            }
        }
        return max;
    }

    private String createEntryName(
            SfcAttachmentTargetModel target,
            Set<String> usedNames) {
        String title = sanitizePathPart(target.getScheduleTitle());
        if (title.length() == 0) {
            title = "no_title";
        }
        String folder = target.getScheduleSid() + "_" + title;
        String fileName = sanitizePathPart(target.getFileName());
        if (fileName.length() == 0) {
            fileName = "bin_" + target.getBinSid();
        }

        String baseName = folder + "/" + target.getBinSid() + "_" + fileName;
        String entryName = baseName;
        int index = 2;
        while (usedNames.contains(entryName)) {
            entryName = baseName + "_" + index;
            index++;
        }
        usedNames.add(entryName);
        return entryName;
    }

    private String sanitizePathPart(String value) {
        if (value == null) {
            return "";
        }
        String sanitized = value.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
        if (sanitized.length() > 80) {
            sanitized = sanitized.substring(0, 80);
        }
        return sanitized;
    }

    private String formatTimestamp(Timestamp timestamp) {
        if (timestamp == null) {
            return "";
        }
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(timestamp);
    }

    public static String createBackupFileName(int keepDays) {
        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        return "schedule_attachment_backup_" + timestamp + "_" + keepDays + "days.zip";
    }

    private String csv(Object value) {
        String text = value == null ? "" : String.valueOf(value);
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }

    private void writeUtf8(OutputStream out, String text) throws IOException {
        out.write(text.getBytes("UTF-8"));
    }

    private void copyFile(File file, OutputStream out) throws IOException {
        byte[] buffer = new byte[8192];
        try (FileInputStream in = new FileInputStream(file)) {
            int len;
            while ((len = in.read(buffer)) != -1) {
                out.write(buffer, 0, len);
            }
        }
    }
}
