from pathlib import Path
import json

ROOT = Path(__file__).resolve().parents[2]
CLIENT = ROOT / "app/src/main/java/com/zulfiqaresports/app/sync"
SCHEMA = ROOT / "docs/server/contracts/data-contract-v3.schema.json"
EXPECTED = {
    "player": {"displayName", "freeFireUid", "mobileNumber", "archived", "archivedAt", "createdAt", "updatedAt"},
    "record": {"recordName", "displayId", "status", "createdAt", "updatedAt", "killsWeight", "damageWeight", "survivalWeight", "finalizedAt", "archivedAt", "statusBeforeArchive", "reopenedAt", "reopenReason", "scoringVersion"},
    "match_stat": {"playerId", "recordId", "slotNumber", "scoringVersion", "kills", "damage", "survivalSeconds", "eliminationNumber", "booyah", "assignedAt", "updatedAt", "statsUpdatedAt", "playerNameSnapshot", "freeFireUidSnapshot"},
    "slot_history": {"recordId", "slotNumber", "previousPlayerId", "newPlayerId", "changedAt"},
    "scoring_rule": {"killsWeight", "damageWeight", "survivalWeight", "updatedAt"},
}

def test_android_change_journal_serializes_each_contract_v3_field():
    source = (CLIENT / "data/RoomChangeJournal.kt").read_text(encoding="utf-8")
    for entity, fields in EXPECTED.items():
        for field in fields:
            assert f'.put("{field}"' in source, f"Android mapper missing {entity}.{field}"

def test_android_pull_adapter_applies_lifecycle_and_identity_snapshots():
    source = (CLIENT / "data/RoomLocalSyncStore.kt").read_text(encoding="utf-8")
    for token in (
        'lifecycleStatus = payload.optString("status"',
        'finalizedAt = payload.optNullableLong("finalizedAt")',
        'archivedAt = payload.optNullableLong("archivedAt")',
        'statusBeforeArchive = payload.optNullableString("statusBeforeArchive")',
        'reopenedAt = payload.optNullableLong("reopenedAt")',
        'reopenReason = payload.optNullableString("reopenReason")',
        'playerNameSnapshot = payload.optNullableString("playerNameSnapshot")',
        'payloadScoringVersion == ownerRecord.scoringVersion',
        'freeFireUidSnapshot = payload.optNullableString("freeFireUidSnapshot")',
    ):
        assert token in source

def test_android_api_client_sends_and_checks_contract_v3():
    source = (CLIENT / "api/SyncApiClient.kt").read_text(encoding="utf-8")
    assert "const val ZFQ_DATA_CONTRACT_VERSION = 3" in source
    assert '.put("contractVersion", ZFQ_DATA_CONTRACT_VERSION)' in source
    assert 'contractVersion=$ZFQ_DATA_CONTRACT_VERSION' in source
    assert '"/v1/contract"' in source

def test_shared_contract_v3_schema_matches_android_entity_field_sets():
    schema = json.loads(SCHEMA.read_text(encoding="utf-8"))
    assert schema["contractVersion"] == 3
    assert schema["maxBatchSize"] == 200
    assert set(schema["supportedEntities"]) == set(EXPECTED)
    for entity, fields in EXPECTED.items():
        definition = schema["$defs"][f"{entity}Payload"]
        assert set(definition["properties"]) == fields
        assert fields.issubset(set(definition["properties"]))
        assert fields.difference({"eliminationNumber", "survivalSeconds"}).issubset(set(definition["required"]))

if __name__ == "__main__":
    tests = [
        test_android_change_journal_serializes_each_contract_v3_field,
        test_android_pull_adapter_applies_lifecycle_and_identity_snapshots,
        test_android_api_client_sends_and_checks_contract_v3,
        test_shared_contract_v3_schema_matches_android_entity_field_sets,
    ]
    for test in tests:
        test()
        print(f"PASS: {test.__name__}")
    print(f"\nResult: {len(tests)}/{len(tests)} checks passed")
