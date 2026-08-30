# -*- coding: utf-8 -*-
"""规则库 JSON 校验脚本(开发期复用)"""
import json, io

d = json.load(io.open(r"E:\warehouse\FengShui\rules\sanhe-rules.json", encoding="utf-8"))
print("JSON OK, version", d["version"])

m = [x["name"] for x in d["mountains24"]]
assert len(m) == 24 and len(set(m)) == 24, "24山数量/重复异常"
print("24山:", "".join(m))

def norm(a):
    return round(a % 360.0, 6)

# 校验1:24 个区间起点应恰好落在 7.5°+15°k(k=0..23)的边界集合上,天然处理子山跨0°
expected_bounds = {round((7.5 + 15 * k) % 360, 6) for k in range(24)}
actual_bounds = {norm(x["from"]) for x in d["mountains24"]}
assert actual_bounds == expected_bounds, "区间边界集合不符: %s" % (actual_bounds ^ expected_bounds)

# 校验2:每山跨度恒为 15°
for x in d["mountains24"]:
    span = norm(x["to"] - x["from"]) or 360.0
    assert abs(span - 15.0) < 1e-9, x["name"] + " 跨度异常: " + str(span)
print("24山角度区间校验 OK(边界对齐 7.5°+15°k,每山 15°)")

# 校验3:四大局十二宫各覆盖24山且不重不漏
pal12 = ["长生", "沐浴", "冠带", "临官", "帝旺", "衰", "病", "死", "墓", "绝", "胎", "养"]
for ju, pal in d["threeHarmony"]["palaces"].items():
    assert set(pal12) <= set(pal.keys()), ju + " 缺宫位"
    mounts = [mm for p in pal12 for mm in pal[p]]
    assert len(mounts) == 24 and len(set(mounts)) == 24, ju + " 宫位覆盖异常: " + "".join(mounts)
    print(ju, "十二宫覆盖24山 OK | 三合:", pal["sanHe"], "| 长生:", pal["growth"])

# 校验4:其余条目
assert len(d["yellowSprings"]["rules"]) == 4 and len(d["eightSha"]["rules"]) == 8
ids = [r["id"] for r in d["formRules"]]
assert len(ids) == len(set(ids)), "formRules id 重复"
print("formRules:", len(ids), "| yellowSprings: 4 | eightSha: 8")
print("ALL CHECKS PASSED")
