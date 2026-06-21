package jp.groupsession.v2.sfc;

import java.sql.Timestamp;

public class SfcAttachmentTargetModel {

    public static final String SOURCE_NORMAL = "SCH_BIN";
    public static final String SOURCE_EXDATA = "SCH_EXDATA_BIN";

    private String sourceKbn__;
    private int scheduleSid__;
    private int exdataSid__;
    private String scheduleTitle__;
    private Timestamp scheduleToDate__;
    private long binSid__;
    private String fileName__;
    private long fileSize__;
    private String downloadUrl__;

    public String getSourceKbn() {
        return sourceKbn__;
    }

    public void setSourceKbn(String sourceKbn) {
        sourceKbn__ = sourceKbn;
    }

    public int getScheduleSid() {
        return scheduleSid__;
    }

    public void setScheduleSid(int scheduleSid) {
        scheduleSid__ = scheduleSid;
    }

    public int getExdataSid() {
        return exdataSid__;
    }

    public void setExdataSid(int exdataSid) {
        exdataSid__ = exdataSid;
    }

    public String getScheduleTitle() {
        return scheduleTitle__;
    }

    public void setScheduleTitle(String scheduleTitle) {
        scheduleTitle__ = scheduleTitle;
    }

    public Timestamp getScheduleToDate() {
        return scheduleToDate__;
    }

    public void setScheduleToDate(Timestamp scheduleToDate) {
        scheduleToDate__ = scheduleToDate;
    }

    public long getBinSid() {
        return binSid__;
    }

    public void setBinSid(long binSid) {
        binSid__ = binSid;
    }

    public String getFileName() {
        return fileName__;
    }

    public void setFileName(String fileName) {
        fileName__ = fileName;
    }

    public long getFileSize() {
        return fileSize__;
    }

    public void setFileSize(long fileSize) {
        fileSize__ = fileSize;
    }

    public String getDownloadUrl() {
        return downloadUrl__;
    }

    public void setDownloadUrl(String downloadUrl) {
        downloadUrl__ = downloadUrl;
    }
}
