#!/usr/bin/env python3
import argparse
import copy
import gzip
import hashlib
import json
import struct
from dataclasses import dataclass
from pathlib import Path

VERSION = "alexander-2026-12-02-v1"
IMPORT_DATE = "2026-12-02"
AIR = {"minecraft:air", "minecraft:cave_air", "minecraft:void_air"}

SPECS = {
    "RATHAUS": {"file": "Rathaus-1-v1.schem", "name": "Rathaus", "entrance": [7, 1, 1], "entrance_type": "opening", "chest": [11, 1, 6], "costs": {"HOLZ": 32, "STEIN": 16}},
    "WOHNHAUS": {"file": "Wohnhaus-1-v1.schem", "name": "Wohnhaus", "entrance": [2, 1, 2], "entrance_type": "door", "chest": [5, 1, 5], "costs": {"HOLZ": 32, "STEIN": 16}},
    "BAUHUETTE": {"file": "Bauhaus-1-v1.schem", "name": "Bauhütte", "entrance": [5, 1, 1], "entrance_type": "door", "chest": [2, 4, 5], "job": "crafter", "costs": {"HOLZ": 32, "STEIN": 16, "SMARAGD": 4}},
    "FARM": {"file": "Farmhaus-1-v1.schem", "name": "Farm", "entrance": [2, 1, 2], "entrance_type": "door", "chest": [5, 1, 5], "job": "composter", "costs": {"HOLZ": 16, "STEIN": 8}},
    "MINE": {"file": "Minerhaus-1-v1.schem", "name": "Mine", "entrance": [3, 1, 2], "entrance_type": "door", "chest": [6, 1, 3], "job": "smithing_table", "costs": {"HOLZ": 16, "STEIN": 32, "SMARAGD": 4}},
    "LAGERHAUS": {"file": "Lagerhaus-1-v1.schem", "name": "Lagerhaus", "entrance": [4, 1, 1], "entrance_type": "opening", "chest": [2, 1, 3], "costs": {"HOLZ": 48, "STEIN": 16, "SMARAGD": 4}},
    "BIBLIOTHEK": {"file": "bibliothek-1-v1.schem", "name": "Bibliothek", "entrance": [5, 1, 1], "entrance_type": "door", "chest": [5, 1, 8], "job": "lectern", "costs": {"HOLZ": 32, "STEIN": 16, "SMARAGD": 8}},
    "WOHNHAUS_II": {"file": "Wohnhaus-2-v1.schem", "name": "Wohnhaus II", "entrance": [2, 1, 3], "entrance_type": "door", "chest": [5, 1, 6], "costs": {"HOLZ": 48, "STEIN": 24, "SMARAGD": 8}},
    "FARM_II": {"file": "Farmhaus-2-v1.schem", "name": "Farm II", "entrance": [2, 1, 3], "entrance_type": "door", "chest": [5, 1, 6], "job": "composter", "costs": {"HOLZ": 32, "STEIN": 16, "SMARAGD": 4}},
    "MINE_II": {"file": "Minerhaus-2-v1.schem", "name": "Mine II", "entrance": [3, 1, 2], "entrance_type": "door", "chest": [6, 1, 3], "job": "smithing_table", "costs": {"HOLZ": 32, "STEIN": 48, "SMARAGD": 8}},
}


@dataclass
class NbtList:
    item_kind: int
    items: list


@dataclass
class Tag:
    kind: int
    value: object


class NbtReader:
    def __init__(self, data):
        self.data = data
        self.offset = 0

    def take(self, length):
        result = self.data[self.offset:self.offset + length]
        if len(result) != length:
            raise ValueError("Unerwartetes NBT-Ende")
        self.offset += length
        return result

    def number(self, fmt):
        return struct.unpack(fmt, self.take(struct.calcsize(fmt)))[0]

    def text(self):
        return self.take(self.number(">H")).decode("utf-8")

    def payload(self, kind):
        if kind in (1, 2, 3, 4, 5, 6):
            formats = {1: ">b", 2: ">h", 3: ">i", 4: ">q", 5: ">f", 6: ">d"}
            return Tag(kind, self.number(formats[kind]))
        if kind == 7:
            return Tag(kind, self.take(self.number(">i")))
        if kind == 8:
            return Tag(kind, self.text())
        if kind == 9:
            item_kind = self.number(">b")
            count = self.number(">i")
            return Tag(kind, NbtList(item_kind, [self.payload(item_kind) for _ in range(count)]))
        if kind == 10:
            result = {}
            while True:
                item_kind = self.number(">b")
                if item_kind == 0:
                    return Tag(kind, result)
                key = self.text()
                result[key] = self.payload(item_kind)
        if kind in (11, 12):
            count = self.number(">i")
            fmt = ">i" if kind == 11 else ">q"
            return Tag(kind, [self.number(fmt) for _ in range(count)])
        raise ValueError(f"Unbekannter NBT-Typ {kind}")


class NbtWriter:
    def __init__(self):
        self.data = bytearray()

    def number(self, fmt, value):
        self.data.extend(struct.pack(fmt, value))

    def text(self, value):
        encoded = value.encode("utf-8")
        self.number(">H", len(encoded))
        self.data.extend(encoded)

    def payload(self, tag):
        if tag.kind in (1, 2, 3, 4, 5, 6):
            formats = {1: ">b", 2: ">h", 3: ">i", 4: ">q", 5: ">f", 6: ">d"}
            self.number(formats[tag.kind], tag.value)
        elif tag.kind == 7:
            self.number(">i", len(tag.value))
            self.data.extend(tag.value)
        elif tag.kind == 8:
            self.text(tag.value)
        elif tag.kind == 9:
            self.number(">b", tag.value.item_kind)
            self.number(">i", len(tag.value.items))
            assert all(item.kind == tag.value.item_kind for item in tag.value.items)
            for item in tag.value.items:
                self.payload(item)
        elif tag.kind == 10:
            for key, value in tag.value.items():
                self.number(">b", value.kind)
                self.text(key)
                self.payload(value)
            self.number(">b", 0)
        elif tag.kind in (11, 12):
            self.number(">i", len(tag.value))
            fmt = ">i" if tag.kind == 11 else ">q"
            for value in tag.value:
                self.number(fmt, value)
        else:
            raise ValueError(f"Unbekannter NBT-Typ {tag.kind}")


def read_nbt(data):
    if data.startswith(b"\x1f\x8b"):
        data = gzip.decompress(data)
    reader = NbtReader(data)
    if reader.number(">b") != 10:
        raise ValueError("NBT-Wurzel ist kein Compound")
    name = reader.text()
    root = reader.payload(10)
    assert reader.offset == len(data), (reader.offset, len(data))
    return name, root


def write_nbt(name, root):
    writer = NbtWriter()
    writer.number(">b", 10)
    writer.text(name)
    writer.payload(root)
    return gzip.compress(bytes(writer.data), compresslevel=9, mtime=0)


def raw(tag):
    if tag.kind == 9:
        return [raw(item) for item in tag.value.items]
    if tag.kind == 10:
        return {key: raw(value) for key, value in tag.value.items()}
    return tag.value


def schematic(root):
    return root.value.get("Schematic", root)


def block_entities_empty(schematic_tag):
    entities = schematic_tag.value.get("Entities")
    if entities is not None:
        assert not entities.value.items, "Entities sind nicht erlaubt"
    blocks = schematic_tag.value["Blocks"]
    tiles = blocks.value.get("BlockEntities")
    if tiles is None:
        return
    for tile in tiles.value.items:
        value = raw(tile)
        nested = value.get("Data", {})
        items = value.get("Items", nested.get("Items", []))
        assert isinstance(items, list) and not items, f"Gefülltes Blockentity-Inventar: {value}"


def sanitize(root):
    result = copy.deepcopy(root)
    schematic_tag = schematic(result)
    block_entities_empty(schematic_tag)
    schematic_tag.value.pop("Entities", None)
    schematic_tag.value["Blocks"].value.pop("BlockEntities", None)
    return result


def varints(data):
    result = []
    value = 0
    shift = 0
    for byte in data:
        value |= (byte & 0x7f) << shift
        if byte & 0x80 == 0:
            result.append(value)
            value = 0
            shift = 0
        else:
            shift += 7
            assert shift <= 35, "Ungültiger VarInt"
    assert shift == 0, "Unvollständiger VarInt"
    return result


def block_data(root):
    data = raw(schematic(root))
    width, height, length = data["Width"], data["Height"], data["Length"]
    palette = data["Blocks"]["Palette"]
    inverse = {value: key for key, value in palette.items()}
    indices = varints(data["Blocks"]["Data"])
    assert len(indices) == width * height * length
    blocks = {}
    for sequence, index in enumerate(indices):
        state = inverse[index]
        if state.split("[", 1)[0] in AIR:
            continue
        x = sequence % width
        z = (sequence // width) % length
        y = sequence // (width * length)
        blocks[(x, y, z)] = state
    return data, blocks


def state_parts(state):
    base, _, suffix = state.partition("[")
    properties = {}
    if suffix:
        for entry in suffix.removesuffix("]").split(","):
            key, value = entry.split("=", 1)
            properties[key] = value
    return base, properties


def point(values):
    return "(" + ", ".join(str(value) for value in values) + ")"


def yaml_point(values):
    return "[" + ", ".join(str(value) for value in values) + "]"


def metadata(spec, data, blocks):
    width, height, length = data["Width"], data["Height"], data["Length"]
    entrance = tuple(spec["entrance"])
    entrance_state = blocks.get(entrance, "minecraft:air")
    base, properties = state_parts(entrance_state)
    if spec["entrance_type"] == "door":
        assert base.endswith("_door") and properties["half"] == "lower", (entrance, entrance_state)
        upper, upper_properties = state_parts(blocks[(entrance[0], entrance[1] + 1, entrance[2])])
        assert upper == base and upper_properties["half"] == "upper"
        assert upper_properties["facing"] == properties["facing"]
        assert upper_properties["hinge"] == properties["hinge"]
    else:
        assert base in AIR and (entrance[0], entrance[1] + 1, entrance[2]) not in blocks
    chest = tuple(spec["chest"])
    chest_state = blocks.get(chest, "minecraft:air")
    chest_base, chest_properties = state_parts(chest_state)
    assert chest_base in AIR or chest_base == "minecraft:chest" and chest_properties.get("type") in {"single", "left", "right"}
    if chest_base == "minecraft:chest" and chest_properties["type"] != "single":
        opposite = "right" if chest_properties["type"] == "left" else "left"
        partners = []
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            partner = chest[0] + dx, chest[1], chest[2] + dz
            if partner not in blocks:
                continue
            partner_base, partner_properties = state_parts(blocks[partner])
            if partner_base == chest_base and partner_properties.get("facing") == chest_properties.get("facing") \
                    and partner_properties.get("type") == opposite:
                partners.append(partner)
        assert len(partners) == 1, (chest, partners)
    job_point = None
    if "job" in spec:
        expected = "minecraft:" + spec["job"]
        matches = [position for position, state in blocks.items() if state_parts(state)[0] == expected]
        assert len(matches) == 1, (spec["job"], matches)
        job_point = matches[0]
    directions = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}
    beds = []
    for foot, state in sorted(blocks.items()):
        base, properties = state_parts(state)
        if not base.endswith("_bed") or properties.get("part") != "foot":
            continue
        dx, dz = directions[properties["facing"]]
        head = foot[0] + dx, foot[1], foot[2] + dz
        head_base, head_properties = state_parts(blocks[head])
        assert head_base == base and head_properties["part"] == "head"
        assert head_properties["facing"] == properties["facing"]
        beds.append((head, foot))
    return {
        "size": [width, height, length],
        "anchor": [0, 0, 0],
        "rotation_center": [(width - 1) // 2, 0, (length - 1) // 2],
        "entrance": list(entrance),
        "chest": list(chest),
        "chest_in_model": chest_base == "minecraft:chest",
        "job": list(job_point) if job_point is not None else None,
        "beds": beds,
        "expected_blocks": len(blocks),
    }


def write_yaml(directory, spec, details, original_name, original_hash, content_hash, offset):
    lines = [
        f"version: {VERSION}", f"name: {spec['name']}", f"size: {yaml_point(details['size'])}",
        f"anchor: {yaml_point(details['anchor'])}", f"rotation-center: {yaml_point(details['rotation_center'])}",
        f"entrance-type: {spec['entrance_type']}", f"entrance: {yaml_point(details['entrance'])}",
        f"builder-chest: {yaml_point(details['chest'])}",
    ]
    if details["job"] is not None:
        lines.append(f"job-site: {yaml_point(details['job'])}")
    if not details["beds"]:
        lines.append("beds: []")
    else:
        lines.append("beds:")
        for head, foot in details["beds"]:
            lines.extend([f"  - head: {yaml_point(head)}", f"    foot: {yaml_point(foot)}"])
    lines.extend(["build_order: layered", f"expected-blocks: {details['expected_blocks']}", "costs:"])
    lines.extend(f"  {key}: {value}" for key, value in spec["costs"].items())
    (directory / "blueprint.yml").write_text("\n".join(lines) + "\n", encoding="utf-8")
    source = [
        "author: Alexander / PraxiOS", f"source-url: internal://fawe/{original_name}",
        "license: Projektintern", f"original-file: {original_name}", f"original-sha256: {original_hash}",
        f"content-sha256: {content_hash}", f"blueprint-version: {VERSION}",
        "changes: Leere Entity-/Blockentitydaten entfernt; Palette, Positionen und Blockzustaende unveraendert",
        f"import-date: '{IMPORT_DATE}'", f"original-offset: {yaml_point(offset)}",
    ]
    (directory / "source.yml").write_text("\n".join(source) + "\n", encoding="utf-8")


def import_one(type_name, spec, source, target):
    original_bytes = (source / spec["file"]).read_bytes()
    original_name, original = read_nbt(original_bytes)
    roundtrip = write_nbt(original_name, original)
    assert read_nbt(roundtrip) == (original_name, original), f"NBT-Roundtrip fehlgeschlagen: {type_name}"
    original_data, original_blocks = block_data(original)
    cleaned = sanitize(original)
    cleaned_bytes = write_nbt(original_name, cleaned)
    cleaned_name, cleaned_read = read_nbt(cleaned_bytes)
    assert cleaned_name == original_name and cleaned_read == cleaned
    cleaned_data, cleaned_blocks = block_data(cleaned_read)
    assert original_blocks == cleaned_blocks
    assert original_data["Blocks"]["Palette"] == cleaned_data["Blocks"]["Palette"]
    assert original_data["Offset"] == cleaned_data["Offset"]
    details = metadata(spec, original_data, original_blocks)
    directory = target / type_name.lower()
    directory.mkdir(parents=True, exist_ok=True)
    (directory / "main.schem").write_bytes(cleaned_bytes)
    original_hash = hashlib.sha256(original_bytes).hexdigest()
    content_hash = hashlib.sha256(cleaned_bytes).hexdigest()
    write_yaml(directory, spec, details, spec["file"], original_hash, content_hash, original_data["Offset"])
    return {"type": type_name, **details, "original_sha256": original_hash, "content_sha256": content_hash}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--input", type=Path, required=True)
    parser.add_argument("--output", type=Path, default=Path("src/main/resources/blueprints"))
    parser.add_argument("--report", type=Path)
    parser.add_argument("--state-output", type=Path)
    args = parser.parse_args()
    report = [import_one(type_name, spec, args.input, args.output) for type_name, spec in SPECS.items()]
    if args.state_output:
        states = {"minecraft:unused", "minecraft:air", "minecraft:cave_air", "minecraft:void_air"}
        for spec in SPECS.values():
            _, root = read_nbt((args.input / spec["file"]).read_bytes())
            states.update(raw(schematic(root))["Blocks"]["Palette"])
        args.state_output.parent.mkdir(parents=True, exist_ok=True)
        args.state_output.write_text("\n".join(sorted(states)) + "\n", encoding="utf-8")
    text = json.dumps(report, ensure_ascii=False, indent=2, default=list) + "\n"
    if args.report:
        args.report.write_text(text, encoding="utf-8")
    print(text)


if __name__ == "__main__":
    main()
