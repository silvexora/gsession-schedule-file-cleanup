create table SFC_CLEANUP_LOG
(
        SFC_LOG_SID      integer       not null,
        SFC_EXEC_KBN     integer       not null,
        SFC_KEEP_DAYS    integer       not null,
        SFC_TARGET_COUNT integer       not null,
        SFC_TARGET_SIZE  bigint        not null,
        SFC_EXEC_USER    integer       not null,
        SFC_EXEC_DATE    timestamp     not null,
        primary key (SFC_LOG_SID)
);
