"""Execute the real AyuGram import against SQLite through an Android DB adapter."""
import os
import re
import shutil
import sqlite3
import subprocess
from pathlib import Path

import pytest

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "TMessagesProj/src/main/java"
ENTITIES = JAVA / "com/radolyn/ayugram/database/entities"


def create_schema(connection):
    base = (ENTITIES / "AyuMessageBase.java").read_text(encoding="utf-8")
    for name in ("DeletedMessage", "EditedMessage", "DeletedMessageReaction", "DeletedDialog",
                 "SpyMessageRead", "SpyMessageContentsRead", "LastSeenEntity"):
        source = (ENTITIES / f"{name}.java").read_text(encoding="utf-8")
        fields = re.findall(r"public (long|int|boolean|String|byte\[\]) (\w+);",
                            source + (base if "extends AyuMessageBase" in source else ""))
        primary = re.search(r"@Entity\(primaryKeys = \{([^}]+)\}", source)
        columns = []
        for kind, field in fields:
            if field in ("fakeId", "fakeReactionId"):
                columns.append(f"`{field}` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL")
            elif kind in ("long", "int", "boolean"):
                columns.append(f"`{field}` INTEGER NOT NULL")
            else:
                columns.append(f"`{field}` {'BLOB' if kind == 'byte[]' else 'TEXT'}")
        if primary:
            columns.append(f"PRIMARY KEY ({primary.group(1)})")
        connection.execute(f"CREATE TABLE `{name}` ({', '.join(columns)})")


def insert(connection, table, **values):
    columns = list(connection.execute(f"PRAGMA table_info(`{table}`)"))
    data = {row[1]: 0 for row in columns if row[3] and not row[5]}
    data.update(values)
    names = ",".join(f"`{key}`" for key in data)
    return connection.execute(f"INSERT INTO `{table}` ({names}) VALUES ({','.join('?' for _ in data)})",
                              list(data.values())).lastrowid


@pytest.fixture(scope="module")
def import_classes(tmp_path_factory):
    if not shutil.which("javac"):
        pytest.skip("JDK required")
    cache = Path(os.environ.get("GRADLE_USER_HOME", Path.home() / ".gradle")) / "caches/modules-2/files-2.1"
    jars = sorted((cache / "org.xerial/sqlite-jdbc").glob("*/*/sqlite-jdbc-*.jar"))
    if not jars:
        pytest.skip("SQLite JDBC from the Gradle cache required")
    output = tmp_path_factory.mktemp("ayu-import")
    source = (JAVA / "app/exteraless/backup/AyuDatabaseImport.java").read_text(encoding="utf-8")
    constants = source[source.index("    private static final String DELETED"):source.index("    private AyuDatabaseImport()")]
    methods = source[source.index("    private static int merge(File file)"):source.rfind("}")]
    harness = (ROOT / "tests/ayu/HistoryImportTest.java").read_text(encoding="utf-8")
    path = output / "HistoryImportTest.java"
    path.write_text(harness.replace("// PRODUCTION_CONSTANTS", constants).replace("// PRODUCTION_IMPORT", methods), encoding="utf-8")
    subprocess.run(["javac", "-encoding", "UTF-8", "-d", str(output), str(path)], check=True)
    return os.pathsep.join(map(str, [output, jars[-1]]))


@pytest.mark.parametrize("scenario", ["new", "existing-reactions", "existing-complete", "existing-partial", "repeat", "owners", "topics", "edits", "last-seen", "rollback", "legacy-reads", "stage-failure"])
def test_history_import_preserves_existing_data_and_is_repeatable(import_classes, tmp_path, scenario):
    source_path, target_path = tmp_path / "source.sqlite", tmp_path / "target.sqlite"
    source, target = sqlite3.connect(source_path), sqlite3.connect(target_path)
    try:
        create_schema(source)
        create_schema(target)
        if scenario in ("new", "existing-reactions", "existing-complete", "existing-partial", "repeat", "owners", "topics", "rollback"):
            message = dict(userId=100, dialogId=-42, messageId=7, topicId=0, text="saved")
            original_id = insert(source, "DeletedMessage", **message)
            insert(source, "DeletedMessageReaction", deletedMessageId=original_id, emoticon="heart", count=2, selfSelected=1)
            if scenario.startswith("existing-"):
                existing_id = insert(target, "DeletedMessage", fakeId=99, **message)
                if scenario in ("existing-complete", "existing-partial"):
                    insert(target, "DeletedMessageReaction", deletedMessageId=existing_id, emoticon="heart", count=5, selfSelected=0)
                if scenario == "existing-partial":
                    insert(source, "DeletedMessageReaction", deletedMessageId=original_id, documentId=77, isCustom=1, count=3)
            if scenario == "owners":
                insert(target, "DeletedMessage", **{**message, "userId": 200})
            if scenario == "topics":
                insert(target, "DeletedMessage", **{**message, "topicId": 9})
            if scenario == "rollback":
                target.execute("CREATE TRIGGER reject_reaction BEFORE INSERT ON DeletedMessageReaction BEGIN SELECT RAISE(ABORT, 'reject reaction'); END")
        if scenario == "edits":
            for edit_date in (10, 11):
                insert(source, "EditedMessage", userId=100, dialogId=-42, messageId=7, entityCreateDate=20, editDate=edit_date)
            insert(target, "EditedMessage", userId=100, dialogId=-42, messageId=7, entityCreateDate=20, editDate=10)
        if scenario == "last-seen":
            for user, seen in ((1, 90), (2, 120), (3, 130)):
                insert(source, "LastSeenEntity", userId=user, lastSeen=seen)
            for user in (1, 2):
                insert(target, "LastSeenEntity", userId=user, lastSeen=100)
        if scenario == "legacy-reads":
            source.execute("DROP TABLE SpyMessageRead")
            source.execute("CREATE TABLE SpyMessageRead(userId INTEGER,dialogId INTEGER,messageId INTEGER,entityCreateDate INTEGER)")
            source.execute("INSERT INTO SpyMessageRead VALUES (100,-42,7,123)")
        source.commit()
        target.commit()
    finally:
        source.close()
        target.close()
    before = source_path.read_bytes()
    result = subprocess.run(["java", "-cp", import_classes, "HistoryImportTest", str(source_path), str(target_path),
                             str(tmp_path / "cache"), "2" if scenario in ("repeat", "edits", "existing-complete", "existing-partial") else "1", scenario],
                            text=True, capture_output=True)
    assert source_path.read_bytes() == before, "Import modified the selected source database"
    assert not list((tmp_path / "cache").glob("*")), "Staged databases were not removed"
    with sqlite3.connect(target_path) as check:
        if scenario in ("rollback", "stage-failure"):
            assert result.returncode != 0, "Import swallowed a failed insert"
            assert check.execute("SELECT count(*) FROM DeletedMessage").fetchone() == (0,), "Failed import left partial messages"
            return
        assert result.returncode == 0, result.stderr
        if scenario in ("new", "existing-reactions", "existing-complete", "existing-partial", "repeat", "owners", "topics"):
            assert check.execute("SELECT count(*) FROM DeletedMessage").fetchone() == ((2 if scenario in ("owners", "topics") else 1),)
            assert check.execute("SELECT count(*) FROM DeletedMessageReaction").fetchone() == ((2 if scenario == "existing-partial" else 1),), "Import lost or duplicated reactions"
            expected = [(100, 0, 5 if scenario in ("existing-complete", "existing-partial") else 2)]
            if scenario == "existing-partial":
                expected.append((100, 0, 3))
            assert check.execute("SELECT m.userId,m.topicId,r.count FROM DeletedMessageReaction r JOIN DeletedMessage m ON m.fakeId=r.deletedMessageId ORDER BY r.fakeReactionId").fetchall() == expected
        elif scenario == "edits":
            assert check.execute("SELECT editDate FROM EditedMessage ORDER BY editDate").fetchall() == [(10,), (11,)]
        elif scenario == "last-seen":
            assert check.execute("SELECT userId,lastSeen FROM LastSeenEntity ORDER BY userId").fetchall() == [(1, 100), (2, 120), (3, 130)]
        elif scenario == "legacy-reads":
            assert check.execute("SELECT date FROM SpyMessageRead").fetchall() == [(123,)]
