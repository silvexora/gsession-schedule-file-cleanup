<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib uri="/WEB-INF/struts-html.tld" prefix="html" %>
<%@ taglib uri="/WEB-INF/struts-bean.tld" prefix="bean" %>
<%@ taglib uri="/WEB-INF/struts-logic.tld" prefix="logic" %>

<html:html>
<head>
  <title>スケジュール添付削除</title>
  <script type="text/javascript">
    function sfcShowProcessing() {
      var message = document.getElementById('sfcProcessing');
      if (message) {
        message.style.display = 'block';
      }
      return true;
    }
  </script>
</head>
<body>
  <h1>スケジュール添付削除</h1>

  <html:form action="/schfileclean/sfc010" onsubmit="return sfcShowProcessing();">
    <p>
      予定終了日から
      <html:text property="keepDays" size="5" />
      日経過した添付ファイルを対象にします。
    </p>

    <fieldset>
      <legend>削除検索対象</legend>
      <p>
        <html:checkbox property="includeNormal" />
        通常/繰り返し展開後の各予定添付 SCH_BIN
      </p>
      <p>
        <html:checkbox property="includeExdata" />
        繰り返し設定本体の添付 SCH_EXDATA_BIN
      </p>
    </fieldset>

    <p>
      <button type="submit" name="CMD" value="preview">削除対象を確認</button>
      <button type="submit" name="CMD" value="backup">バックアップZIP作成</button>
      <button type="submit" name="CMD" value="execute">削除実行</button>
      <button type="submit" name="CMD" value="physical">物理削除(退避)</button>
    </p>

    <p>
      <html:checkbox property="executeConfirm" />
      表示された対象を確認しました。
    </p>
    <p>
      物理削除(退避)は、対象添付の紐付けを削除し、参照がなくなったファイルだけを
      WEB-INF/sfc_physical_delete 配下へ移動します。
    </p>
  </html:form>

  <p id="sfcProcessing" style="display: none;">
    処理中です。対象ファイルが多い場合は時間がかかります。
  </p>

  <logic:notEmpty name="sfc010Form" property="resultMessage">
    <p><bean:write name="sfc010Form" property="resultMessage" /></p>
  </logic:notEmpty>

  <logic:notEmpty name="sfc010Form" property="targetSummary">
    <p><bean:write name="sfc010Form" property="targetSummary" /></p>
  </logic:notEmpty>

  <logic:notEmpty name="sfc010Form" property="targetList">
    <table border="1" cellpadding="4" cellspacing="0">
      <tr>
        <th>対象テーブル</th>
        <th>予定SID</th>
        <th>繰り返し設定SID</th>
        <th>タイトル</th>
        <th>予定終了日</th>
        <th>添付SID</th>
        <th>ファイル名</th>
        <th>サイズ</th>
        <th>ダウンロード</th>
      </tr>
      <logic:iterate id="target" name="sfc010Form" property="targetList">
        <tr>
          <td><bean:write name="target" property="sourceKbn" /></td>
          <td><bean:write name="target" property="scheduleSid" /></td>
          <td><bean:write name="target" property="exdataSid" /></td>
          <td><bean:write name="target" property="scheduleTitle" /></td>
          <td><bean:write name="target" property="scheduleToDate" /></td>
          <td><bean:write name="target" property="binSid" /></td>
          <td><bean:write name="target" property="fileName" /></td>
          <td><bean:write name="target" property="fileSize" /></td>
          <td>
            <a href='<bean:write name="target" property="downloadUrl" />'>ダウンロード</a>
          </td>
        </tr>
      </logic:iterate>
    </table>
  </logic:notEmpty>
</body>
</html:html>
