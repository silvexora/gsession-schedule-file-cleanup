package jp.groupsession.v2.sfc;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SfcAttachmentCleanupService {

    public List<SfcAttachmentTargetModel> preview(Connection con, int keepDays)
    throws SQLException {
        return preview(con, keepDays, true, true);
    }

    public List<SfcAttachmentTargetModel> preview(
            Connection con,
            int keepDays,
            boolean includeNormal,
            boolean includeExdata)
    throws SQLException {
        SfcAttachmentCleanupDao dao = new SfcAttachmentCleanupDao(con);
        Timestamp borderDate = createBorderDate(keepDays);
        List<SfcAttachmentTargetModel> targets =
            new ArrayList<SfcAttachmentTargetModel>();
        if (includeNormal) {
            targets.addAll(dao.selectNormalTargets(borderDate));
        }
        if (includeExdata) {
            targets.addAll(dao.selectExdataTargets(borderDate));
        }
        return targets;
    }

    public SfcCleanupResult execute(Connection con, int keepDays, int userSid)
    throws SQLException {
        return execute(con, keepDays, userSid, true, true);
    }

    public SfcCleanupResult execute(
            Connection con,
            int keepDays,
            int userSid,
            boolean includeNormal,
            boolean includeExdata)
    throws SQLException {
        boolean autoCommit = con.getAutoCommit();
        con.setAutoCommit(false);
        try {
            SfcAttachmentCleanupDao dao = new SfcAttachmentCleanupDao(con);
            List<SfcAttachmentTargetModel> targets =
                preview(con, keepDays, includeNormal, includeExdata);
            int linkDeleteCount = dao.deleteNormalLinks(targets);
            int exdataLinkDeleteCount = dao.deleteExdataLinks(targets);
            int binDeleteCount = dao.logicalDeleteBins(targets, userSid);
            Set<Long> targetBinSids = collectBinSids(targets);
            List<SfcPhysicalDeleteTargetModel> physicalTargets =
                dao.selectPhysicalDeleteTargets(targetBinSids);
            dao.insertPhysicalCandidates(physicalTargets, userSid);
            con.commit();
            return new SfcCleanupResult(
                targets.size(),
                linkDeleteCount,
                exdataLinkDeleteCount,
                binDeleteCount);
        } catch (SQLException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(autoCommit);
        }
    }

    public Timestamp createBorderDate(int keepDays) {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DATE, -keepDays);
        return new Timestamp(calendar.getTimeInMillis());
    }

    private Set<Long> collectBinSids(List<SfcAttachmentTargetModel> targets) {
        Set<Long> binSids = new HashSet<Long>();
        for (SfcAttachmentTargetModel target : targets) {
            binSids.add(Long.valueOf(target.getBinSid()));
        }
        return binSids;
    }

    public static class SfcCleanupResult {
        private final int targetCount__;
        private final int linkDeleteCount__;
        private final int exdataLinkDeleteCount__;
        private final int binDeleteCount__;

        public SfcCleanupResult(
                int targetCount,
                int linkDeleteCount,
                int exdataLinkDeleteCount,
                int binDeleteCount) {
            targetCount__ = targetCount;
            linkDeleteCount__ = linkDeleteCount;
            exdataLinkDeleteCount__ = exdataLinkDeleteCount;
            binDeleteCount__ = binDeleteCount;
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
    }
}
