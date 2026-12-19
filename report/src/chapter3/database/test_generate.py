import contextlib
import io
import json
import shutil
import tempfile
import unittest
from pathlib import Path
from unittest import mock

import generate


class SchemaGraphTest(unittest.TestCase):
    def test_inventory_and_later_alter(self):
        nodes, edges = generate.schema()
        self.assertEqual(len(nodes), 54)
        self.assertEqual(len(edges), 84)
        self.assertEqual(len({node["id"] for node in nodes}), 54)
        self.assertIn(
            {
                "source": "ingredient_purchases",
                "column": "updated_by_id",
                "target": "accounts",
                "target_column": "id",
            },
            edges,
        )
        account_roles = next(node for node in nodes if node["id"] == "account_roles")
        self.assertEqual(
            [column["name"] for column in account_roles["columns"] if column["pk"]],
            ["account_id", "role_id"],
        )

    def test_check_detects_modified_inventory(self):
        data = json.loads(generate.OUTPUT.read_text())
        data["edges"].pop()
        with tempfile.TemporaryDirectory() as directory:
            output = Path(directory) / "schema.json"
            output.write_text(json.dumps(data))
            with (
                mock.patch.object(generate, "OUTPUT", output),
                mock.patch("sys.argv", ["generate.py", "--check"]),
            ):
                with self.assertRaisesRegex(SystemExit, "does not match"):
                    generate.main()

    def test_check_detects_new_alter_reference(self):
        with tempfile.TemporaryDirectory() as directory:
            migrations = Path(directory)
            for sql in generate.MIGRATIONS.glob("*.sql"):
                shutil.copy(sql, migrations / sql.name)
            (migrations / "V99__test.sql").write_text(
                "ALTER TABLE customers ADD COLUMN auditor_id uuid REFERENCES accounts;"
            )
            with (
                mock.patch.object(generate, "MIGRATIONS", migrations),
                mock.patch("sys.argv", ["generate.py", "--check"]),
                contextlib.redirect_stdout(io.StringIO()),
            ):
                with self.assertRaisesRegex(SystemExit, "does not match"):
                    generate.main()


if __name__ == "__main__":
    unittest.main()
