package jp.groupsession.v2.sfc.sfc010;

import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.sql.Connection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.struts.action.ActionForm;
import org.apache.struts.action.ActionForward;
import org.apache.struts.action.ActionMapping;

import jp.groupsession.v2.cmn.model.base.CmnBinfModel;
import jp.groupsession.v2.sfc.SfcAttachmentBackupService;
import jp.groupsession.v2.sfc.SfcAttachmentCleanupDao;
import jp.groupsession.v2.sfc.SfcAttachmentCleanupService;
import jp.groupsession.v2.sfc.SfcAttachmentCleanupService.SfcCleanupResult;
import jp.groupsession.v2.sfc.SfcAttachmentTargetModel;
import jp.groupsession.v2.sfc.SfcPhysicalDeleteService;
import jp.groupsession.v2.sfc.SfcPhysicalDeleteService.SfcPhysicalDeleteResult;
import jp.groupsession.v2.struts.AdminAction;

public class Sfc010Action extends AdminAction {

    private static final String CMD_PREVIEW = "preview";
    private static final String CMD_EXECUTE = "execute";
    private static final String CMD_BACKUP = "backup";
    private static final String CMD_DOWNLOAD = "download";
    private static final String CMD_PHYSICAL = "physical";
    private static final String CMD_PREVIEW_JP = "削除対象を確認";
    private static final String CMD_EXECUTE_JP = "削除実行";
    private static final String CMD_BACKUP_JP = "バックアップZIP作成";

    @Override
    public ActionForward executeAction(
            ActionMapping map,
            ActionForm form,
            HttpServletRequest req,
            HttpServletResponse res,
            Connection con) throws Exception {

        if (canNotAdminAccess(req, form)) {
            return getNotAdminGroupErrorPage(map, req);
        }

        Sfc010Form thisForm = (Sfc010Form) form;
        normalizeInitialCondition(thisForm);
        normalizeKeepDays(thisForm);

        String cmd = thisForm.getCMD();
        SfcAttachmentCleanupService service = new SfcAttachmentCleanupService();

        if (isCommand(cmd, CMD_DOWNLOAD, null)) {
            doDownload(con, req, res, thisForm);
            return null;
        }

        if (isCommand(cmd, CMD_BACKUP, CMD_BACKUP_JP)) {
            doBackup(con, res, thisForm);
            return null;
        }

        if (isCommand(cmd, CMD_PHYSICAL, null)) {
            if (!thisForm.isExecuteConfirm()) {
                List<SfcAttachmentTargetModel> targets =
                    service.preview(
                        con,
                        thisForm.getKeepDays(),
                        thisForm.isIncludeNormal(),
                        thisForm.isIncludeExdata());
                setTargetList(con, thisForm, targets);
                thisForm.setResultMessage(
                    "物理削除(退避)は確認チェック後に実行してください。");
                return map.findForward("success");
            }

            SfcPhysicalDeleteService physicalDeleteService =
                new SfcPhysicalDeleteService();
            SfcPhysicalDeleteResult result = physicalDeleteService.execute(
                con,
                thisForm.getKeepDays(),
                getSessionUserSid(req),
                thisForm.isIncludeNormal(),
                thisForm.isIncludeExdata(),
                getAppRootPath());
            setTargetList(
                con,
                thisForm,
                service.preview(
                    con,
                    thisForm.getKeepDays(),
                    thisForm.isIncludeNormal(),
                    thisForm.isIncludeExdata()));
            thisForm.setResultMessage(
                "物理削除(退避)を実行しました。対象 "
                + result.getTargetCount()
                + " 件、紐付け削除 " + result.getLinkDeleteCount()
                + " 件、拡張紐付け削除 " + result.getExdataLinkDeleteCount()
                + " 件、バイナリ論理削除 " + result.getBinDeleteCount()
                + " 件、退避ファイル " + result.getMovedCount()
                + " 件、退避サイズ " + formatSize(result.getMovedSize())
                + "、退避先 " + result.getBackupDir());
            thisForm.setExecuteConfirm(false);
            return map.findForward("success");
        }

        if (isCommand(cmd, CMD_EXECUTE, CMD_EXECUTE_JP)) {
            if (!thisForm.isExecuteConfirm()) {
                List<SfcAttachmentTargetModel> targets =
                    service.preview(
                        con,
                        thisForm.getKeepDays(),
                        thisForm.isIncludeNormal(),
                        thisForm.isIncludeExdata());
                setTargetList(con, thisForm, targets);
                thisForm.setResultMessage("確認チェック後に削除実行してください。");
                return map.findForward("success");
            }

            int userSid = getSessionUserSid(req);
            SfcCleanupResult result =
                service.execute(
                    con,
                    thisForm.getKeepDays(),
                    userSid,
                    thisForm.isIncludeNormal(),
                    thisForm.isIncludeExdata());
            setTargetList(
                con,
                thisForm,
                service.preview(
                    con,
                    thisForm.getKeepDays(),
                    thisForm.isIncludeNormal(),
                    thisForm.isIncludeExdata()));
            thisForm.setResultMessage(
                "削除対象 " + result.getTargetCount()
                + " 件、紐付け削除 " + result.getLinkDeleteCount()
                + " 件、拡張紐付け削除 " + result.getExdataLinkDeleteCount()
                + " 件、バイナリ論理削除 " + result.getBinDeleteCount()
                + " 件を処理しました。");
            thisForm.setExecuteConfirm(false);
            return map.findForward("success");
        }

        if (isCommand(cmd, CMD_PREVIEW, CMD_PREVIEW_JP)) {
            List<SfcAttachmentTargetModel> targets =
                service.preview(
                    con,
                    thisForm.getKeepDays(),
                    thisForm.isIncludeNormal(),
                    thisForm.isIncludeExdata());
            setTargetList(con, thisForm, targets);
            thisForm.setResultMessage(
                "削除対象は " + targets.size() + " 件です。");
        }

        return map.findForward("success");
    }

    private boolean isCommand(String cmd, String asciiCmd, String jpCmd) {
        if (cmd == null) {
            return false;
        }
        return cmd.equals(asciiCmd) || (jpCmd != null && cmd.equals(jpCmd));
    }

    private void doBackup(
            Connection con,
            HttpServletResponse res,
            Sfc010Form form) throws Exception {
        SfcAttachmentBackupService backupService = new SfcAttachmentBackupService();
        String fileName = SfcAttachmentBackupService.createBackupFileName(form.getKeepDays());

        File tempZip = File.createTempFile("sfc_backup_", ".zip");
        try (OutputStream out = new java.io.FileOutputStream(tempZip)) {
            backupService.writeBackupZip(
                con,
                form.getKeepDays(),
                form.isIncludeNormal(),
                form.isIncludeExdata(),
                getAppRootPath(),
                out);
        }

        res.setContentType("application/zip");
        setAttachmentHeader(res, fileName);
        res.setContentLengthLong(tempZip.length());

        try (FileInputStream in = new FileInputStream(tempZip);
                OutputStream out = res.getOutputStream()) {
            byte[] buffer = new byte[8192];
            int len;
            while ((len = in.read(buffer)) != -1) {
                out.write(buffer, 0, len);
            }
        } finally {
            tempZip.delete();
        }
    }

    private void doDownload(
            Connection con,
            HttpServletRequest req,
            HttpServletResponse res,
            Sfc010Form form) throws Exception {
        if (!isPreviewTarget(con, form.getKeepDays(), form.getBinSid())) {
            res.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        SfcAttachmentBackupService backupService = new SfcAttachmentBackupService();
        CmnBinfModel binModel =
            backupService.getDownloadBin(con, form.getBinSid(), getAppRootPath());
        File file = backupService.resolveDownloadFile(binModel, getAppRootPath());
        if (file == null || !file.exists() || !file.isFile()) {
            res.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        res.setContentType("application/octet-stream");
        setAttachmentHeader(res, binModel.getBinFileName());
        res.setContentLengthLong(file.length());

        try (FileInputStream in = new FileInputStream(file);
                OutputStream out = res.getOutputStream()) {
            byte[] buffer = new byte[8192];
            int len;
            while ((len = in.read(buffer)) != -1) {
                out.write(buffer, 0, len);
            }
        }
    }

    private boolean isPreviewTarget(Connection con, int keepDays, long binSid)
    throws Exception {
        SfcAttachmentCleanupService service = new SfcAttachmentCleanupService();
        List<SfcAttachmentTargetModel> targets =
            service.preview(con, keepDays, true, true);
        for (SfcAttachmentTargetModel target : targets) {
            if (target.getBinSid() == binSid) {
                return true;
            }
        }
        return false;
    }

    private void setAttachmentHeader(HttpServletResponse res, String fileName)
    throws Exception {
        String safeAsciiName = createAsciiFileName(fileName);
        String encodedName = URLEncoder.encode(
            fileName == null ? safeAsciiName : fileName,
            "UTF-8").replace("+", "%20");
        res.setHeader(
            "Content-Disposition",
            "attachment; filename=\"" + safeAsciiName + "\"; filename*=UTF-8''" + encodedName);
    }

    private String createAsciiFileName(String value) {
        if (value == null || value.length() == 0) {
            return "download";
        }

        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if ((ch >= 'a' && ch <= 'z')
                    || (ch >= 'A' && ch <= 'Z')
                    || (ch >= '0' && ch <= '9')
                    || ch == '.'
                    || ch == '_'
                    || ch == '-') {
                builder.append(ch);
            } else {
                builder.append('_');
            }
        }

        String safeName = builder.toString();
        if (safeName.length() == 0) {
            return "download";
        }
        return safeName;
    }

    private void normalizeKeepDays(Sfc010Form form) {
        if (form.getKeepDays() <= 0) {
            form.setKeepDays(90);
        }
    }

    private void normalizeInitialCondition(Sfc010Form form) {
        if (form.getCMD() == null || form.getCMD().length() == 0) {
            form.setIncludeNormal(true);
            form.setIncludeExdata(true);
        }
    }

    private void setTargetList(
            Connection con,
            Sfc010Form form,
            List<SfcAttachmentTargetModel> targets) throws Exception {
        for (SfcAttachmentTargetModel target : targets) {
            target.setDownloadUrl(
                "../schfileclean/sfc010.do?CMD=download&keepDays="
                + form.getKeepDays()
                + "&binSid=" + target.getBinSid());
        }
        form.setTargetList(targets);
        form.setTargetSummary(createTargetSummary(con, targets));
    }

    private String createTargetSummary(Connection con, List<SfcAttachmentTargetModel> targets)
    throws Exception {
        Set<Long> uniqueBinSids = new HashSet<Long>();
        Map<Long, Long> uniqueSizes = new HashMap<Long, Long>();
        for (SfcAttachmentTargetModel target : targets) {
            Long binSid = Long.valueOf(target.getBinSid());
            uniqueBinSids.add(binSid);
            if (!uniqueSizes.containsKey(binSid)) {
                uniqueSizes.put(binSid, Long.valueOf(target.getFileSize()));
            }
        }

        long totalSize = 0;
        for (Long size : uniqueSizes.values()) {
            totalSize += size.longValue();
        }

        SfcAttachmentCleanupDao dao = new SfcAttachmentCleanupDao(con);
        long deleteSize = dao.estimateLogicalDeleteSize(targets);

        return "対象行数 " + targets.size()
            + " 件 / 対象ファイル数 " + uniqueBinSids.size()
            + " 件 / 対象ファイル合計 " + formatSize(totalSize)
            + " / 容量削減見込み " + formatSize(deleteSize);
    }

    private String formatSize(long size) {
        double value = size;
        String[] units = {"B", "KB", "MB", "GB", "TB"};
        int unitIndex = 0;
        while (value >= 1024 && unitIndex < units.length - 1) {
            value = value / 1024;
            unitIndex++;
        }
        if (unitIndex == 0) {
            return size + " B";
        }
        return String.format("%.1f %s", Double.valueOf(value), units[unitIndex]);
    }
}
