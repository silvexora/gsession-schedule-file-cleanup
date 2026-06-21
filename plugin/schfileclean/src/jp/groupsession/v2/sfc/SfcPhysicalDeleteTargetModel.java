package jp.groupsession.v2.sfc;

public class SfcPhysicalDeleteTargetModel {

    private long binSid__;
    private String fileName__;
    private String filePath__;
    private long fileSize__;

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

    public String getFilePath() {
        return filePath__;
    }

    public void setFilePath(String filePath) {
        filePath__ = filePath;
    }

    public long getFileSize() {
        return fileSize__;
    }

    public void setFileSize(long fileSize) {
        fileSize__ = fileSize;
    }
}
