#!/usr/bin/env python3
"""Unit tests of version_index.py's rename pairing: python -m unittest tools/dev/test_version_index.py (or from tools/dev)."""
import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import version_index as v  # noqa: E402


class FakeVersion:
    def __init__(self, classes):
        self.classes = classes


def members(methods=(), fields=()):
    return {"methods": set(methods), "fields": set(fields)}


class OppositeNames(unittest.TestCase):
    def test_reversed_pairs_seen_in_the_tables(self):
        for old, new in [("noBlockCollision", "hasBlockCollision"), ("noPlayersCloseForSpawning", "anyPlayerCloseEnoughForSpawning"),
                         ("UNSIGNED", "REJECT_ALL"), ("getControllingPassenger", "getControlledVehicle"), ("addPassenger", "removePassenger")]:
            self.assertTrue(v.opposite_names(old, new), (old, new))

    def test_plain_renames_stay(self):
        for old, new in [("setRecord", "setRecordWithoutPlaying"), ("forEachAccessibleSection", "forEachAccessibleNonEmptySection"),
                         ("canSee", "hasLineOfSight"), ("getBrightness", "getLightLevelDependentMagicValue"), ("inflate", "inflatedBy"),
                         ("percent", "progress")]:
            self.assertFalse(v.opposite_names(old, new), (old, new))


class WrongPairing(unittest.TestCase):
    def test_reviewed_pairs(self):
        self.assertTrue(v.wrong_pairing("net/minecraft/world/entity/item/PrimedTnt", "life", "DEFAULT_FUSE_TIME"))
        self.assertTrue(v.wrong_pairing("net/minecraft/world/level/SpawnData", "DEFAULT_TYPE", "ENTITY_TAG"))
        self.assertTrue(v.wrong_pairing("net/minecraft/client/GuiMessageTag", "chatFiltered", "systemSinglePlayer"))

    def test_plain_renames_stay(self):
        # an instance field that became a constant, or the other way, can still be the same member
        self.assertFalse(v.wrong_pairing("net/minecraft/client/gui/screens/inventory/EnchantmentScreen", "BOOK_MODEL", "bookModel"))
        self.assertFalse(v.wrong_pairing("a/C", "canSee", "hasLineOfSight"))


class DiffMembers(unittest.TestCase):
    def pair(self, old, new):
        a = FakeVersion({"a/C": members(methods=[(old, "(I)Z")])})
        b = FakeVersion({"a/C": members(methods=[(new, "(I)Z")])})
        return v.diff_members(a, b, {})

    def test_opposite_meaning_is_removed_not_renamed(self):
        renames, _desc, removed = self.pair("noPlayersClose", "anyPlayerClose")
        self.assertEqual(renames, [])
        self.assertEqual(removed, [("method", "a/C", "noPlayersClose", "(I)Z")])

    def test_lambda_is_never_a_target(self):
        renames, _desc, removed = self.pair("buttonsClear", "lambda$error$2")
        self.assertEqual(renames, [])
        self.assertEqual(len(removed), 1)

    def test_unique_descriptor_rename_stays(self):
        renames, _desc, removed = self.pair("canSee", "hasLineOfSight")
        self.assertEqual([r[3] for r in renames], ["hasLineOfSight"])
        self.assertEqual(removed, [])


if __name__ == "__main__":
    unittest.main()
