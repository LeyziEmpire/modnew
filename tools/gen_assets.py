#!/usr/bin/env python3
"""Генерирует текстуры, модели, рецепты, лут и lang-файлы для мода.
Запуск из корня проекта:  python3 tools/gen_assets.py
Чтобы добавить имплант: допиши строку в IMPLANTS и константу в Implant.java.
"""
import json, os, struct, zlib

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
RES = os.path.join(ROOT, "src", "main", "resources")
ASSETS = os.path.join(RES, "assets", "bodymod")
DATA = os.path.join(RES, "data", "bodymod")
MC = "minecraft:"

# id, kind, accent color, EN name, RU name, EN desc, RU desc, shapeless recipe
IMPLANTS = [
    ("cyber_eye", "head", (60, 220, 255), "Cyber Eye", "Кибер-глаз",
     "Night Vision", "Ночное зрение",
     ["ender_eye", "golden_carrot", "iron_ingot", "redstone"]),
    ("gill_implant", "head", (60, 160, 255), "Gill Implant", "Жаберный имплант",
     "Water Breathing", "Дыхание под водой",
     ["nautilus_shell", "prismarine_shard", "iron_ingot", "redstone"]),
    ("neural_core", "head", (190, 90, 255), "Neural Core", "Нейроядро",
     "Haste I, Luck I", "Спешка I, удача I",
     ["diamond", "emerald", "redstone", "iron_ingot"]),

    ("titanium_ribs", "torso", (200, 205, 215), "Titanium Ribs", "Титановые рёбра",
     "Resistance I", "Сопротивление урону I",
     ["iron_block", "iron_ingot", "iron_ingot", "redstone"]),
    ("reactor_heart", "torso", (255, 70, 70), "Reactor Heart", "Реакторное сердце",
     "Health Boost II, Regeneration I", "Прилив здоровья II, регенерация I",
     ["golden_apple", "diamond", "redstone_block", "iron_ingot"]),

    ("pistol_arm", "arm", (255, 200, 60), "Pistol Arm", "Рука-пистолет",
     "Shoots a bullet (7 damage). Hold to autofire.", "Выстрел пулей (7 урона). Можно удерживать.",
     ["dispenser", "iron_ingot", "iron_ingot", "gunpowder", "redstone"]),
    ("gravity_arm", "arm", (120, 120, 255), "Gravity Arm", "Гравитационная рука",
     "Blasts entities away. Sneak: pulls them in.", "Отталкивает всё впереди. С Shift — притягивает.",
     ["ender_pearl", "ender_pearl", "sticky_piston", "iron_ingot", "redstone"]),
    ("portal_arm", "arm", (60, 160, 255), "Portal Arm", "Портальная рука",
     "Shoots blue/orange portals in turn. Sneak: close them.", "Стреляет синим/оранжевым порталом по очереди. С Shift — убрать порталы.",
     ["ender_eye", "ender_eye", "obsidian", "diamond", "iron_ingot"]),
    ("flame_arm", "arm", (255, 130, 30), "Flame Arm", "Огненная рука",
     "Flamethrower. Hold to burn.", "Огнемёт. Удерживай для поджога.",
     ["blaze_rod", "blaze_rod", "flint_and_steel", "iron_ingot", "redstone"]),
    ("blade_arm", "arm", (220, 240, 255), "Blade Arm", "Рука-лезвие",
     "Sweeping blade strike (9 damage).", "Размашистый удар лезвием (9 урона).",
     ["diamond_sword", "iron_ingot", "iron_ingot", "redstone"]),
    ("titan_arm", "arm", (255, 170, 40), "Titan Arm", "Титановая рука",
     "Strength II, Haste I", "Сила II, спешка I",
     ["diamond_pickaxe", "iron_block", "redstone", "blaze_powder"]),

    ("spring_legs", "leg", (90, 230, 90), "Spring Legs", "Пружинные ноги",
     "Jump Boost II, no fall damage", "Прыгучесть II, нет урона от падения",
     ["slime_block", "piston", "piston", "iron_ingot"]),
    ("turbo_legs", "leg", (255, 240, 80), "Turbo Legs", "Турбо-ноги",
     "Speed I. Active: dash forward.", "Скорость I. Активно: рывок вперёд.",
     ["iron_boots", "sugar", "sugar", "redstone", "gold_ingot"]),
    ("rocket_legs", "leg", (255, 100, 40), "Rocket Legs", "Ракетные ноги",
     "Active: rocket jump. No fall damage.", "Активно: ракетный прыжок. Нет урона от падения.",
     ["firework_rocket", "firework_rocket", "iron_boots", "iron_ingot", "redstone"]),
    ("aqua_legs", "leg", (60, 200, 220), "Aqua Legs", "Водные ноги",
     "Dolphin's Grace", "Грация дельфина",
     ["prismarine_crystals", "prismarine_shard", "iron_ingot", "redstone"]),
    ("lava_legs", "leg", (255, 90, 20), "Lava Legs", "Лавовые ноги",
     "Fire Resistance", "Огнестойкость",
     ["magma_cream", "magma_cream", "blaze_powder", "iron_ingot", "redstone"]),

    # ---- новые ----
    ("sonar_visor", "head", (80, 255, 160), "Sonar Visor", "Сонар-визор",
     "Active: highlights all creatures within 24 blocks for 8 s.", "Активно: подсвечивает всех существ в 24 блоках на 8 с.",
     ["compass", "spider_eye", "glowstone_dust", "iron_ingot"]),
    ("abyss_lens", "head", (40, 120, 200), "Abyss Lens", "Глубинная линза",
     "Conduit Power", "Мощь морского стража",
     ["nautilus_shell", "prismarine_crystals", "glass", "iron_ingot", "redstone"]),
    ("overdrive_core", "torso", (255, 220, 60), "Overdrive Core", "Ядро форсажа",
     "Active: Speed II and Strength I for 10 s.", "Активно: скорость II и сила I на 10 с.",
     ["redstone_block", "sugar", "blaze_powder", "iron_ingot", "gold_ingot"]),
    ("shock_chassis", "torso", (180, 180, 255), "Shock Chassis", "Ударный каркас",
     "Active: shockwave, damages and flings creatures within 6 blocks.", "Активно: ударная волна, ранит и отбрасывает всех в 6 блоках.",
     ["tnt", "piston", "iron_block", "redstone"]),
    ("grapple_arm", "arm", (200, 200, 200), "Grapple Arm", "Рука-крюк",
     "Active: pulls you to the spot you aim at (40 blocks).", "Активно: подтягивает тебя к точке прицела (40 блоков).",
     ["fishing_rod", "string", "iron_ingot", "iron_ingot", "piston"]),
    ("lightning_arm", "arm", (255, 255, 120), "Lightning Arm", "Громовая рука",
     "Active: calls lightning where you aim.", "Активно: бьёт молнией туда, куда целишься.",
     ["lightning_rod", "lightning_rod", "copper_ingot", "diamond", "redstone"]),
    ("freeze_arm", "arm", (150, 230, 255), "Freeze Arm", "Ледяная рука",
     "Frost ray: slows and damages. Hold to keep firing.", "Ледяной луч: замедляет и ранит. Можно удерживать.",
     ["packed_ice", "packed_ice", "snow_block", "iron_ingot", "redstone"]),
    ("grenade_arm", "arm", (110, 200, 70), "Grenade Arm", "Рука-гранатомёт",
     "Active: launches a TNT grenade (explodes, breaks blocks!).", "Активно: запускает гранату из TNT (взрывает блоки!).",
     ["tnt", "tnt", "dispenser", "iron_ingot", "redstone"]),
    ("medic_arm", "arm", (255, 120, 160), "Medic Arm", "Рука-медик",
     "Active: heals 4 hearts and gives Regeneration.", "Активно: лечит 4 сердца и даёт регенерацию.",
     ["golden_apple", "glistering_melon_slice", "iron_ingot", "redstone"]),
    ("feather_legs", "leg", (240, 240, 255), "Feather Legs", "Пёрышковые ноги",
     "Slow Falling", "Плавное падение",
     ["feather", "feather", "phantom_membrane", "iron_ingot"]),
    ("stomp_legs", "leg", (160, 130, 100), "Stomp Legs", "Ноги-топтуны",
     "Active: ground pound shockwave. No fall damage.", "Активно: удар о землю с ударной волной. Нет урона от падения.",
     ["iron_block", "piston", "piston", "iron_boots", "redstone"]),
    ("blink_legs", "leg", (170, 90, 255), "Blink Legs", "Ноги-блинк",
     "Active: teleports you up to 12 blocks forward.", "Активно: телепорт вперёд до 12 блоков.",
     ["ender_pearl", "ender_pearl", "ender_eye", "iron_boots", "iron_ingot"]),
    ("sprinter_legs", "leg", (255, 200, 90), "Sprinter Legs", "Ноги-спринтеры",
     "Speed II", "Скорость II",
     ["iron_boots", "sugar", "sugar", "sugar", "redstone", "gold_ingot"]),

    # ---- позвоночник ----
    ("sandevistan", "spine", (255, 60, 90), "Sandevistan", "Сандевистан",
     "Active: slows time around you (20 blocks) and makes you super fast for 8 s. Brief weakness afterwards.",
     "Активно: замедляет время вокруг (20 блоков), а ты становишься сверхбыстрым на 8 с. После — короткая слабость.",
     ["clock", "ender_eye", "redstone_block", "diamond", "iron_ingot", "sugar"]),
    ("apogeus_sandevistan", "spine", (255, 200, 60), "Apogeus Sandevistan", "Сандевистан «Апогей»",
     "Upgraded: 12 s, 30 block radius, faster recharge.",
     "Улучшенный: 12 с, радиус 30 блоков, быстрее перезарядка.",
     ["bodymod:sandevistan", "diamond_block", "redstone_block", "netherite_scrap"]),
    ("reflex_spine", "spine", (90, 230, 255), "Reflex Spine", "Рефлекторный позвоночник",
     "Speed I, Haste I", "Скорость I, спешка I",
     ["bone_block", "sugar", "redstone", "iron_ingot", "gold_ingot"]),
    ("kinetic_spine", "spine", (255, 140, 60), "Kinetic Spine", "Кинетический позвоночник",
     "Strength I, Resistance I", "Сила I, сопротивление I",
     ["bone_block", "piston", "iron_block", "redstone"]),

    # ---- ещё импланты ----
    ("optic_camo", "head", (120, 255, 200), "Optic Camo", "Оптический камуфляж",
     "Active: invisibility for 10 s.", "Активно: невидимость на 10 с.",
     ["glass", "glass", "fermented_spider_eye", "ender_eye", "iron_ingot"]),
    ("emp_chassis", "torso", (90, 160, 255), "EMP Chassis", "ЭМИ-каркас",
     "Active: EMP, weakens and slows creatures within 10 blocks.", "Активно: ЭМИ, ослабляет и замедляет всех в 10 блоках.",
     ["lightning_rod", "iron_block", "redstone_block", "ender_pearl"]),
    ("adrenal_pump", "torso", (255, 90, 120), "Adrenal Pump", "Адреналиновый насос",
     "Active: Resistance II, Regeneration II and absorption for 8 s.", "Активно: сопротивление II, регенерация II и поглощение на 8 с.",
     ["golden_apple", "glistering_melon_slice", "redstone_block", "iron_ingot"]),
    ("railgun_arm", "arm", (140, 255, 255), "Railgun Arm", "Рука-рельсотрон",
     "Active: piercing shot through everything in line (14 damage).", "Активно: пробивающий выстрел сквозь всё на линии (14 урона).",
     ["crossbow", "diamond", "redstone_block", "iron_block", "ender_pearl"]),
    ("shield_arm", "arm", (200, 200, 255), "Shield Arm", "Рука-щит",
     "Active: absorption hearts and Resistance III for 5 s.", "Активно: сердца поглощения и сопротивление III на 5 с.",
     ["shield", "iron_block", "gold_ingot", "redstone"]),
    ("toxin_arm", "arm", (120, 220, 60), "Toxin Arm", "Токсичная рука",
     "Poison cloud: poisons creatures in front. Hold to spray.", "Ядовитое облако: травит всех впереди. Можно удерживать.",
     ["poisonous_potato", "spider_eye", "fermented_spider_eye", "iron_ingot", "redstone"]),
    ("hover_legs", "leg", (230, 230, 255), "Hover Legs", "Ховер-ноги",
     "Active: hover jump with slow falling.", "Активно: ховер-прыжок с плавным падением.",
     ["phantom_membrane", "phantom_membrane", "firework_rocket", "iron_boots", "redstone"]),
]


def write(path, content):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(content)


def write_json(path, obj):
    write(path, json.dumps(obj, indent=2, ensure_ascii=False) + "\n")


# ---------------- PNG ----------------
def save_png(path, rows):
    raw = b"".join(b"\x00" + bytes(c for px in row for c in px) for row in rows)

    def chunk(t, d):
        body = t + d
        return struct.pack(">I", len(d)) + body + struct.pack(">I", zlib.crc32(body) & 0xFFFFFFFF)

    data = (b"\x89PNG\r\n\x1a\n"
            + chunk(b"IHDR", struct.pack(">IIBBBBB", 16, 16, 8, 6, 0, 0, 0))
            + chunk(b"IDAT", zlib.compress(raw, 9))
            + chunk(b"IEND", b""))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(data)


def rect(x0, y0, x1, y1):
    return {(x, y) for x in range(x0, x1 + 1) for y in range(y0, y1 + 1)}


def mask_and_accent(kind):
    if kind == "head":
        m = {(x, y) for x in range(16) for y in range(16)
             if ((x - 7.5) / 5.5) ** 2 + ((y - 7.5) / 6.5) ** 2 <= 1}
        return m, rect(5, 6, 10, 8)
    if kind == "torso":
        m = rect(4, 2, 11, 13) | rect(3, 2, 12, 4)
        return m, rect(6, 5, 9, 8)
    if kind == "arm":
        m = rect(2, 6, 11, 10) | rect(11, 4, 14, 11)
        return m, rect(6, 7, 8, 9)
    if kind == "spine":
        m = set()
        for y in (1, 5, 9, 13):
            m |= rect(5, y, 10, y + 2)
            m |= rect(7, y + 3, 8, y + 3)
        m |= rect(7, 1, 8, 14)
        return m, rect(7, 1, 8, 14)
    m = rect(6, 1, 10, 10) | rect(5, 10, 13, 13)  # leg
    return m, rect(7, 3, 8, 7)


def icon(kind, accent):
    mask, acc = mask_and_accent(kind)
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            if (x, y) not in mask:
                row.append((0, 0, 0, 0))
                continue
            edge = any((x + dx, y + dy) not in mask for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            if edge:
                row.append((28, 30, 40, 255))
            elif (x, y) in acc:
                row.append(accent + (255,))
            else:
                s = 1.15 - y * 0.03
                row.append((min(255, int(165 * s)), min(255, int(170 * s)), min(255, int(182 * s)), 255))
        rows.append(row)
    return rows


def block_tex(base, border, line):
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                row.append(border + (255,))
            elif line and (x in (7, 8) or y in (7, 8)):
                row.append(line + (255,))
            else:
                n = ((x * 7 + y * 13) % 5) - 2
                row.append((base[0] + n, base[1] + n, base[2] + n, 255))
        rows.append(row)
    return rows


# ---------------- Ресурсы ----------------
def main():
    # текстуры предметов + модели
    for iid, kind, accent, *_ in IMPLANTS:
        save_png(os.path.join(ASSETS, "textures", "item", iid + ".png"), icon(kind, accent))
        write_json(os.path.join(ASSETS, "models", "item", iid + ".json"),
                   {"parent": "minecraft:item/generated", "textures": {"layer0": f"bodymod:item/{iid}"}})

    # блок
    save_png(os.path.join(ASSETS, "textures", "block", "augment_bench_top.png"),
             block_tex((72, 78, 94), (36, 40, 52), (60, 200, 255)))
    save_png(os.path.join(ASSETS, "textures", "block", "augment_bench_side.png"),
             block_tex((98, 104, 120), (40, 44, 56), None))
    save_png(os.path.join(ASSETS, "textures", "block", "augment_bench_bottom.png"),
             block_tex((46, 50, 62), (30, 32, 42), None))
    write_json(os.path.join(ASSETS, "models", "block", "augment_bench.json"), {
        "parent": "minecraft:block/cube_bottom_top",
        "textures": {
            "top": "bodymod:block/augment_bench_top",
            "side": "bodymod:block/augment_bench_side",
            "bottom": "bodymod:block/augment_bench_bottom",
        }})
    write_json(os.path.join(ASSETS, "blockstates", "augment_bench.json"),
               {"variants": {"": {"model": "bodymod:block/augment_bench"}}})
    write_json(os.path.join(ASSETS, "models", "item", "augment_bench.json"),
               {"parent": "bodymod:block/augment_bench"})

    # дроп и инструмент
    write_json(os.path.join(DATA, "loot_table", "blocks", "augment_bench.json"), {
        "type": "minecraft:block",
        "pools": [{
            "rolls": 1.0, "bonus_rolls": 0.0,
            "entries": [{"type": "minecraft:item", "name": "bodymod:augment_bench"}],
            "conditions": [{"condition": "minecraft:survives_explosion"}]}],
        "random_sequence": "bodymod:blocks/augment_bench"})
    write_json(os.path.join(RES, "data", "minecraft", "tags", "block", "mineable", "pickaxe.json"),
               {"replace": False, "values": ["bodymod:augment_bench"]})

    # рецепты
    write_json(os.path.join(DATA, "recipe", "augment_bench.json"), {
        "type": "minecraft:crafting_shaped", "category": "misc",
        "pattern": ["III", "RCR", "III"],
        "key": {"I": {"item": MC + "iron_ingot"}, "R": {"item": MC + "redstone"},
                "C": {"item": MC + "crafting_table"}},
        "result": {"id": "bodymod:augment_bench", "count": 1}})
    for iid, _k, _c, _en, _ru, _ed, _rd, recipe in IMPLANTS:
        write_json(os.path.join(DATA, "recipe", iid + ".json"), {
            "type": "minecraft:crafting_shapeless", "category": "misc",
            "ingredients": [{"item": r if ":" in r else MC + r} for r in recipe],
            "result": {"id": "bodymod:" + iid, "count": 1}})

    # lang
    common = {
        "en_us": {
            "block.bodymod.augment_bench": "Augment Bench",
            "itemGroup.bodymod": "Body Workshop",
            "key.categories.bodymod": "Body Workshop",
            "key.bodymod.right_arm": "Right arm ability",
            "key.bodymod.left_arm": "Left arm ability",
            "key.bodymod.right_leg": "Right leg ability",
            "key.bodymod.left_leg": "Left leg ability",
            "key.bodymod.head": "Head ability",
            "key.bodymod.torso": "Torso ability",
            "key.bodymod.spine": "Spine ability",
            "bodymod.kind.spine": "Spine",
            "bodymod.slot.spine": "Spine",
            "bodymod.sandevistan.active": "Sandevistan: %s s",
            "bodymod.sandevistan.end": "Sandevistan overheated",
            "bodymod.gui.remove": "Remove implant",
            "bodymod.gui.remove_all": "Remove all",
            "bodymod.gui.equipped": "equipped",
            "bodymod.gui.pick_slot": "Click a body part on the left",
            "bodymod.gui.hint": "Click an implant to install it",
            "bodymod.gui.key": "Key: %s",
            "bodymod.kind.head": "Head", "bodymod.kind.torso": "Torso",
            "bodymod.kind.arm": "Arm", "bodymod.kind.leg": "Leg",
            "bodymod.slot.head": "Head", "bodymod.slot.torso": "Torso",
            "bodymod.slot.left_arm": "Left arm", "bodymod.slot.right_arm": "Right arm",
            "bodymod.slot.left_leg": "Left leg", "bodymod.slot.right_leg": "Right leg",
            "bodymod.installed": "Installed %s -> %s",
            "bodymod.removed_all": "All implants removed",
            "bodymod.status.header": "=== Your implants ===",
            "bodymod.status.line": "%s: %s",
            "bodymod.status.empty": "(natural)",
            "bodymod.tooltip.fits": "Fits: %s",
            "bodymod.tooltip.active": "Has an active ability",
            "bodymod.tooltip.hand_hint": "Right-click the bench: main hand = right side, off hand = left side",
            "bodymod.portal.blue": "Blue portal placed",
            "bodymod.portal.orange": "Orange portal placed",
            "bodymod.portal.no_surface": "No suitable surface",
            "bodymod.portal.cleared": "Portals closed",
        },
        "ru_ru": {
            "block.bodymod.augment_bench": "Верстак аугментаций",
            "itemGroup.bodymod": "Мастерская тела",
            "key.categories.bodymod": "Мастерская тела",
            "key.bodymod.right_arm": "Способность правой руки",
            "key.bodymod.left_arm": "Способность левой руки",
            "key.bodymod.right_leg": "Способность правой ноги",
            "key.bodymod.left_leg": "Способность левой ноги",
            "key.bodymod.head": "Способность головы",
            "key.bodymod.torso": "Способность торса",
            "key.bodymod.spine": "Способность позвоночника",
            "bodymod.kind.spine": "Позвоночник",
            "bodymod.slot.spine": "Позвоночник",
            "bodymod.sandevistan.active": "Сандевистан: %s с",
            "bodymod.sandevistan.end": "Сандевистан перегрелся",
            "bodymod.gui.remove": "Снять имплант",
            "bodymod.gui.remove_all": "Снять всё",
            "bodymod.gui.equipped": "установлен",
            "bodymod.gui.pick_slot": "Выбери часть тела слева",
            "bodymod.gui.hint": "Клик по импланту — установить",
            "bodymod.gui.key": "Клавиша: %s",
            "bodymod.kind.head": "Голова", "bodymod.kind.torso": "Торс",
            "bodymod.kind.arm": "Рука", "bodymod.kind.leg": "Нога",
            "bodymod.slot.head": "Голова", "bodymod.slot.torso": "Торс",
            "bodymod.slot.left_arm": "Левая рука", "bodymod.slot.right_arm": "Правая рука",
            "bodymod.slot.left_leg": "Левая нога", "bodymod.slot.right_leg": "Правая нога",
            "bodymod.installed": "Установлено: %s -> %s",
            "bodymod.removed_all": "Все импланты сняты",
            "bodymod.status.header": "=== Твои импланты ===",
            "bodymod.status.line": "%s: %s",
            "bodymod.status.empty": "(родная часть)",
            "bodymod.tooltip.fits": "Подходит: %s",
            "bodymod.tooltip.active": "Есть активная способность",
            "bodymod.tooltip.hand_hint": "ПКМ по верстаку: основная рука = правая сторона, вторая рука = левая",
            "bodymod.portal.blue": "Синий портал поставлен",
            "bodymod.portal.orange": "Оранжевый портал поставлен",
            "bodymod.portal.no_surface": "Нет подходящей поверхности",
            "bodymod.portal.cleared": "Порталы закрыты",
        },
    }
    for iid, _k, _c, en, ru, ed, rd, _r in IMPLANTS:
        common["en_us"][f"item.bodymod.{iid}"] = en
        common["en_us"][f"item.bodymod.{iid}.desc"] = ed
        common["ru_ru"][f"item.bodymod.{iid}"] = ru
        common["ru_ru"][f"item.bodymod.{iid}.desc"] = rd
    for lang, d in common.items():
        write_json(os.path.join(ASSETS, "lang", lang + ".json"), d)

    print("OK:", len(IMPLANTS), "implants")


if __name__ == "__main__":
    main()
