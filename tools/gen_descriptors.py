"""Movement Gear: writes data/descriptors/*.json (the Jump Pad building and the three hand-held gear items). Never rename these files or the
mod id once people placed the pieces: the loader makes each piece's saved uid from "edenmod:<mod id>:<file name>".
Usage: python3 tools/gen_descriptors.py <data/descriptors folder>
"""
import json, os, sys, copy
HERE = os.path.dirname(os.path.abspath(__file__))
OUT = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, '..', 'data', 'descriptors')
os.makedirs(OUT, exist_ok=True)
TPL = json.load(open(os.path.join(HERE, 'descriptor-template.json')))

def jhash(s):
    h = 0
    for ch in s: h = (31 * h + ord(ch)) & 0xFFFFFFFF
    return h - (1 << 32) if h >= 1 << 31 else h

def model_uid(name): return jhash(name.replace('_', '-').replace(' ', '-') + ' FBX')

def part(uid, behaviour=35, colliders=True, ox=0.0, oy=0.0, oz=0.0, ax=0.0, ay=0.0, az=0.0, scale=1.0, params=()):
    return {"PartUid": uid, "CustomBehaviourId": behaviour, "ActivationMode": 0, "AngleX": ax, "AngleY": ay, "AngleZ": az,
            "OffsetX": ox, "OffsetY": oy, "OffsetZ": oz, "Scale": scale, "NoColliders": not colliders, "Parameters": list(params)}

def descriptor(fname, name, text, main, children=(), grid=True, size=0.25):
    d = copy.deepcopy(TPL)
    d['Name'] = name; d['Description'] = text
    m = dict(main); m['ActivationMode'] = 1
    if children: m['Childrens'] = list(children)
    d['Main'] = m
    d['ElementSize'] = size
    d['PositionOnGrid'] = grid; d['AngleOnGrid'] = grid; d['PlaceOnGround'] = True; d['DefaultAngleAdd'] = 90.0
    with open(os.path.join(OUT, fname + '.json'), 'w') as f: json.dump(d, f, indent=2)
    print(fname, '->', name)

# behaviour 35 = forwarded to the mod: it finds placed pads (onPieceUpdate), switches the power (onPieceUse)
# and pushes the top plate up when it launches you (onPieceMatrix)
descriptor('movement-jump-pad', 'Jump Pad', 'Step on it to be launched into the air. Use it to change the power.',
           part(model_uid('MgJumpPadBase')),
           [part(model_uid('MgJumpPadTop'), colliders=False, oy=0.075)])

# hand-held gear items, crafted like the game's own tools (the code adds them to the Tools recipes, next to the
# Rock Deposit Scanner, with their costs and unlock): TypeUid 2 = a tool you hold, ClassId 0 = the game's plain item
# (using it does nothing by itself, the mod's code gives it its ability while you hold it). No behaviour 35 here.
def item(fname, name, text, model):
    d = copy.deepcopy(TPL)
    d['Name'] = name; d['Description'] = text
    m = part(model_uid(model), behaviour=0, colliders=True); m['ActivationMode'] = 1
    d['Main'] = m
    d['TypeUid'] = 2; d['ClassId'] = 0
    d['PositionOnGrid'] = False; d['AngleOnGrid'] = False; d['PlaceOnGround'] = True
    d['CanBeCrafted'] = False; d['Price'] = 200; d['LeftHanded'] = False
    d['IsPersistent'] = True
    with open(os.path.join(OUT, fname + '.json'), 'w') as f: json.dump(d, f, indent=2)
    print(fname, '->', name, '(hand-held item)')

item('movement-grappling-hook', 'Grappling Hook', 'Hold it and click (or press G) to fire a hook at what you aim at and reel yourself in.', 'MgGrappleItem')
item('movement-glider', 'Glider', 'Hold it and hold the glide key while falling to glide where you look.', 'MgGliderItem')
item('movement-rangefinder', 'Rangefinder', 'Hold it to see the distance and height of what you aim at. Click to mark a measurement.', 'MgRangeItem')
