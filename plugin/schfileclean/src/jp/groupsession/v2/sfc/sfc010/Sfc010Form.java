package jp.groupsession.v2.sfc.sfc010;

import java.util.ArrayList;
import java.util.List;

import org.apache.struts.action.ActionForm;
import org.apache.struts.action.ActionMapping;

import javax.servlet.http.HttpServletRequest;

import jp.groupsession.v2.sfc.SfcAttachmentTargetModel;

public class Sfc010Form extends ActionForm {

    private String CMD__;
    private int keepDays__ = 90;
    private long binSid__;
    private boolean includeNormal__ = true;
    private boolean includeExdata__ = true;
    private boolean executeConfirm__;
    private String resultMessage__;
    private String targetSummary__;
    private List<SfcAttachmentTargetModel> targetList__ =
        new ArrayList<SfcAttachmentTargetModel>();

    @Override
    public void reset(ActionMapping mapping, HttpServletRequest request) {
        includeNormal__ = false;
        includeExdata__ = false;
        executeConfirm__ = false;
    }

    public String getCMD() {
        return CMD__;
    }

    public void setCMD(String cmd) {
        CMD__ = cmd;
    }

    public int getKeepDays() {
        return keepDays__;
    }

    public void setKeepDays(int keepDays) {
        keepDays__ = keepDays;
    }

    public long getBinSid() {
        return binSid__;
    }

    public void setBinSid(long binSid) {
        binSid__ = binSid;
    }

    public boolean isIncludeNormal() {
        return includeNormal__;
    }

    public void setIncludeNormal(boolean includeNormal) {
        includeNormal__ = includeNormal;
    }

    public boolean isIncludeExdata() {
        return includeExdata__;
    }

    public void setIncludeExdata(boolean includeExdata) {
        includeExdata__ = includeExdata;
    }

    public boolean isExecuteConfirm() {
        return executeConfirm__;
    }

    public void setExecuteConfirm(boolean executeConfirm) {
        executeConfirm__ = executeConfirm;
    }

    public String getResultMessage() {
        return resultMessage__;
    }

    public void setResultMessage(String resultMessage) {
        resultMessage__ = resultMessage;
    }

    public String getTargetSummary() {
        return targetSummary__;
    }

    public void setTargetSummary(String targetSummary) {
        targetSummary__ = targetSummary;
    }

    public List<SfcAttachmentTargetModel> getTargetList() {
        return targetList__;
    }

    public void setTargetList(List<SfcAttachmentTargetModel> targetList) {
        targetList__ = targetList;
    }
}
