package jp.groupsession.v2.sfc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import jp.co.sjts.util.dao.AbstractDao;
import jp.groupsession.v2.cmn.GSConst;

public class SfcAttachmentCleanupDao extends AbstractDao {

    public SfcAttachmentCleanupDao(Connection con) {
        super(con);
    }

    public List<SfcAttachmentTargetModel> selectNormalTargets(Timestamp borderDate)
    throws SQLException {
        String sql =
            "select"
            + "  SCH_DATA.SCD_SID,"
            + "  SCH_DATA.SCD_TITLE,"
            + "  SCH_DATA.SCD_TO_DATE,"
            + "  CMN_BINF.BIN_SID,"
            + "  CMN_BINF.BIN_FILE_NAME,"
            + "  CMN_BINF.BIN_FILE_SIZE"
            + " from"
            + "  SCH_DATA"
            + "  inner join SCH_BIN on SCH_DATA.SCD_SID = SCH_BIN.SCD_SID"
            + "  inner join CMN_BINF on SCH_BIN.BIN_SID = CMN_BINF.BIN_SID"
            + " where"
            + "  SCH_DATA.SCD_TO_DATE < ?"
            + "  and CMN_BINF.BIN_JKBN = ?"
            + " order by"
            + "  SCH_DATA.SCD_TO_DATE asc,"
            + "  SCH_DATA.SCD_SID asc,"
            + "  CMN_BINF.BIN_SID asc";

        List<SfcAttachmentTargetModel> targets = new ArrayList<SfcAttachmentTargetModel>();
        try (PreparedStatement ps = getCon().prepareStatement(sql)) {
            ps.setTimestamp(1, borderDate);
            ps.setInt(2, GSConst.JTKBN_TOROKU);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SfcAttachmentTargetModel target = new SfcAttachmentTargetModel();
                    target.setSourceKbn(SfcAttachmentTargetModel.SOURCE_NORMAL);
                    target.setScheduleSid(rs.getInt("SCD_SID"));
                    target.setScheduleTitle(rs.getString("SCD_TITLE"));
                    target.setScheduleToDate(rs.getTimestamp("SCD_TO_DATE"));
                    target.setBinSid(rs.getLong("BIN_SID"));
                    target.setFileName(rs.getString("BIN_FILE_NAME"));
                    target.setFileSize(rs.getLong("BIN_FILE_SIZE"));
                    targets.add(target);
                }
            }
        }
        return targets;
    }

    public List<SfcAttachmentTargetModel> selectExdataTargets(Timestamp borderDate)
    throws SQLException {
        String sql =
            "select"
            + "  SCH_EXDATA.SCE_SID,"
            + "  SCH_EXDATA.SCE_TITLE,"
            + "  SCH_EXDATA.SCE_DATE_TO,"
            + "  CMN_BINF.BIN_SID,"
            + "  CMN_BINF.BIN_FILE_NAME,"
            + "  CMN_BINF.BIN_FILE_SIZE"
            + " from"
            + "  SCH_EXDATA"
            + "  inner join SCH_EXDATA_BIN"
            + "    on SCH_EXDATA.SCE_SID = SCH_EXDATA_BIN.SCE_SID"
            + "  inner join CMN_BINF on SCH_EXDATA_BIN.BIN_SID = CMN_BINF.BIN_SID"
            + " where"
            + "  SCH_EXDATA.SCE_DATE_TO < ?"
            + "  and CMN_BINF.BIN_JKBN = ?"
            + " order by"
            + "  SCH_EXDATA.SCE_DATE_TO asc,"
            + "  SCH_EXDATA.SCE_SID asc,"
            + "  CMN_BINF.BIN_SID asc";

        List<SfcAttachmentTargetModel> targets = new ArrayList<SfcAttachmentTargetModel>();
        try (PreparedStatement ps = getCon().prepareStatement(sql)) {
            ps.setTimestamp(1, borderDate);
            ps.setInt(2, GSConst.JTKBN_TOROKU);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SfcAttachmentTargetModel target = new SfcAttachmentTargetModel();
                    target.setSourceKbn(SfcAttachmentTargetModel.SOURCE_EXDATA);
                    target.setScheduleSid(0);
                    target.setExdataSid(rs.getInt("SCE_SID"));
                    target.setScheduleTitle(rs.getString("SCE_TITLE"));
                    target.setScheduleToDate(rs.getTimestamp("SCE_DATE_TO"));
                    target.setBinSid(rs.getLong("BIN_SID"));
                    target.setFileName(rs.getString("BIN_FILE_NAME"));
                    target.setFileSize(rs.getLong("BIN_FILE_SIZE"));
                    targets.add(target);
                }
            }
        }
        return targets;
    }

    public int deleteNormalLinks(List<SfcAttachmentTargetModel> targets) throws SQLException {
        String sql = "delete from SCH_BIN where SCD_SID = ? and BIN_SID = ?";
        int count = 0;
        try (PreparedStatement ps = getCon().prepareStatement(sql)) {
            for (SfcAttachmentTargetModel target : targets) {
                if (!SfcAttachmentTargetModel.SOURCE_NORMAL.equals(target.getSourceKbn())) {
                    continue;
                }
                ps.setInt(1, target.getScheduleSid());
                ps.setLong(2, target.getBinSid());
                ps.addBatch();
            }
            int[] results = ps.executeBatch();
            for (int result : results) {
                if (result > 0) {
                    count += result;
                }
            }
        }
        return count;
    }

    public int deleteExdataLinks(List<SfcAttachmentTargetModel> targets) throws SQLException {
        String sql = "delete from SCH_EXDATA_BIN where SCE_SID = ? and BIN_SID = ?";
        int count = 0;
        try (PreparedStatement ps = getCon().prepareStatement(sql)) {
            for (SfcAttachmentTargetModel target : targets) {
                if (!SfcAttachmentTargetModel.SOURCE_EXDATA.equals(target.getSourceKbn())) {
                    continue;
                }
                ps.setInt(1, target.getExdataSid());
                ps.setLong(2, target.getBinSid());
                ps.addBatch();
            }
            int[] results = ps.executeBatch();
            for (int result : results) {
                if (result > 0) {
                    count += result;
                }
            }
        }
        return count;
    }

    public int logicalDeleteBins(List<SfcAttachmentTargetModel> targets, int userSid)
    throws SQLException {
        String sql =
            "update CMN_BINF"
            + " set BIN_JKBN = ?,"
            + "     BIN_UPUSER = ?,"
            + "     BIN_UPDATE = current_timestamp"
            + " where BIN_SID = ?"
            + "   and BIN_JKBN = ?"
            + "   and not exists ("
            + "     select 1 from SCH_BIN"
            + "      where SCH_BIN.BIN_SID = CMN_BINF.BIN_SID"
            + "   )"
            + "   and not exists ("
            + "     select 1 from SCH_EXDATA_BIN"
            + "      where SCH_EXDATA_BIN.BIN_SID = CMN_BINF.BIN_SID"
            + "   )";

        int count = 0;
        try (PreparedStatement ps = getCon().prepareStatement(sql)) {
            for (SfcAttachmentTargetModel target : targets) {
                ps.setInt(1, GSConst.JTKBN_DELETE);
                ps.setInt(2, userSid);
                ps.setLong(3, target.getBinSid());
                ps.setInt(4, GSConst.JTKBN_TOROKU);
                ps.addBatch();
            }
            int[] results = ps.executeBatch();
            for (int result : results) {
                if (result > 0) {
                    count += result;
                }
            }
        }
        return count;
    }

    public long estimateLogicalDeleteSize(List<SfcAttachmentTargetModel> targets)
    throws SQLException {
        Map<Long, Integer> selectedRefCount = new HashMap<Long, Integer>();
        Map<Long, Long> fileSizeMap = new HashMap<Long, Long>();
        Set<Long> binSids = new HashSet<Long>();

        for (SfcAttachmentTargetModel target : targets) {
            Long binSid = Long.valueOf(target.getBinSid());
            binSids.add(binSid);
            fileSizeMap.put(binSid, Long.valueOf(target.getFileSize()));
            Integer count = selectedRefCount.get(binSid);
            if (count == null) {
                count = Integer.valueOf(0);
            }
            selectedRefCount.put(binSid, Integer.valueOf(count.intValue() + 1));
        }

        long size = 0;
        for (Long binSid : binSids) {
            int totalRefCount = countBinReferences(binSid.longValue());
            Integer selectedCount = selectedRefCount.get(binSid);
            if (selectedCount != null
                    && totalRefCount > 0
                    && totalRefCount == selectedCount.intValue()) {
                Long fileSize = fileSizeMap.get(binSid);
                if (fileSize != null) {
                    size += fileSize.longValue();
                }
            }
        }
        return size;
    }

    public List<SfcPhysicalDeleteTargetModel> selectPhysicalDeleteTargets(
            Set<Long> binSids)
    throws SQLException {
        String sql =
            "select"
            + "  BIN_SID,"
            + "  BIN_FILE_NAME,"
            + "  BIN_FILE_PATH,"
            + "  BIN_FILE_SIZE"
            + " from"
            + "  CMN_BINF"
            + " where"
            + "  BIN_SID = ?"
            + "  and BIN_JKBN = ?"
            + "  and not exists ("
            + "    select 1 from SCH_BIN"
            + "     where SCH_BIN.BIN_SID = CMN_BINF.BIN_SID"
            + "  )"
            + "  and not exists ("
            + "    select 1 from SCH_EXDATA_BIN"
            + "     where SCH_EXDATA_BIN.BIN_SID = CMN_BINF.BIN_SID"
            + "  )"
            + " order by"
            + "  BIN_SID asc";

        List<SfcPhysicalDeleteTargetModel> targets =
            new ArrayList<SfcPhysicalDeleteTargetModel>();
        try (PreparedStatement ps = getCon().prepareStatement(sql)) {
            for (Long binSid : binSids) {
                ps.setLong(1, binSid.longValue());
                ps.setInt(2, GSConst.JTKBN_DELETE);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        SfcPhysicalDeleteTargetModel target =
                            new SfcPhysicalDeleteTargetModel();
                        target.setBinSid(rs.getLong("BIN_SID"));
                        target.setFileName(rs.getString("BIN_FILE_NAME"));
                        target.setFilePath(rs.getString("BIN_FILE_PATH"));
                        target.setFileSize(rs.getLong("BIN_FILE_SIZE"));
                        targets.add(target);
                    }
                }
            }
        }
        return targets;
    }

    public List<SfcPhysicalDeleteTargetModel> selectPendingPhysicalDeleteTargets()
    throws SQLException {
        createPhysicalCandidateTable();
        String sql =
            "select"
            + "  CMN_BINF.BIN_SID,"
            + "  CMN_BINF.BIN_FILE_NAME,"
            + "  CMN_BINF.BIN_FILE_PATH,"
            + "  CMN_BINF.BIN_FILE_SIZE"
            + " from"
            + "  SFC_PHYSICAL_CANDIDATE"
            + "  inner join CMN_BINF"
            + "    on SFC_PHYSICAL_CANDIDATE.BIN_SID = CMN_BINF.BIN_SID"
            + " where"
            + "  CMN_BINF.BIN_JKBN = ?"
            + "  and not exists ("
            + "    select 1 from SCH_BIN"
            + "     where SCH_BIN.BIN_SID = CMN_BINF.BIN_SID"
            + "  )"
            + "  and not exists ("
            + "    select 1 from SCH_EXDATA_BIN"
            + "     where SCH_EXDATA_BIN.BIN_SID = CMN_BINF.BIN_SID"
            + "  )"
            + " order by"
            + "  CMN_BINF.BIN_SID asc";

        List<SfcPhysicalDeleteTargetModel> targets =
            new ArrayList<SfcPhysicalDeleteTargetModel>();
        try (PreparedStatement ps = getCon().prepareStatement(sql)) {
            ps.setInt(1, GSConst.JTKBN_DELETE);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SfcPhysicalDeleteTargetModel target =
                        new SfcPhysicalDeleteTargetModel();
                    target.setBinSid(rs.getLong("BIN_SID"));
                    target.setFileName(rs.getString("BIN_FILE_NAME"));
                    target.setFilePath(rs.getString("BIN_FILE_PATH"));
                    target.setFileSize(rs.getLong("BIN_FILE_SIZE"));
                    targets.add(target);
                }
            }
        }
        return targets;
    }

    public void insertPhysicalCandidates(
            List<SfcPhysicalDeleteTargetModel> targets,
            int userSid)
    throws SQLException {
        createPhysicalCandidateTable();
        String sql =
            "merge into SFC_PHYSICAL_CANDIDATE"
            + " (BIN_SID, SFC_AUID, SFC_ADATE)"
            + " key (BIN_SID)"
            + " values (?, ?, current_timestamp)";
        try (PreparedStatement ps = getCon().prepareStatement(sql)) {
            for (SfcPhysicalDeleteTargetModel target : targets) {
                ps.setLong(1, target.getBinSid());
                ps.setInt(2, userSid);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public void deletePhysicalCandidates(Set<Long> binSids)
    throws SQLException {
        createPhysicalCandidateTable();
        String sql = "delete from SFC_PHYSICAL_CANDIDATE where BIN_SID = ?";
        try (PreparedStatement ps = getCon().prepareStatement(sql)) {
            for (Long binSid : binSids) {
                ps.setLong(1, binSid.longValue());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private void createPhysicalCandidateTable() throws SQLException {
        String sql =
            "create table if not exists SFC_PHYSICAL_CANDIDATE"
            + " ("
            + "   BIN_SID bigint not null,"
            + "   SFC_AUID integer not null,"
            + "   SFC_ADATE timestamp not null,"
            + "   primary key (BIN_SID)"
            + " )";
        try (PreparedStatement ps = getCon().prepareStatement(sql)) {
            ps.executeUpdate();
        }
    }

    private int countBinReferences(long binSid) throws SQLException {
        String sql =
            "select"
            + "  (select count(*) from SCH_BIN where BIN_SID = ?) +"
            + "  (select count(*) from SCH_EXDATA_BIN where BIN_SID = ?)"
            + "  as REF_COUNT";

        try (PreparedStatement ps = getCon().prepareStatement(sql)) {
            ps.setLong(1, binSid);
            ps.setLong(2, binSid);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("REF_COUNT");
                }
            }
        }
        return 0;
    }
}
