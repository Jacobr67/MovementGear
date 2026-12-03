"""Movement Gear: the three hand-held gear items (original models, the game's compiled model format via kit.py).

  MgGrappleItem   Grappling Hook launcher: pistol grip, launcher body, barrel with a three-pronged hook, cable spool
  MgGliderItem    Glider: a folding delta wing on a mast above a hand grip
  MgRangeItem     Rangefinder: twin-lens optic with a laser emitter and a glowing back display

Item frame (like the game's other hand-held tools): origin = where the hand holds it, +Y up, -X = forward (the end
that points where you look), Z = sideways. Units: metres; the game shows held tools at 0.75 scale.
Usage: python3 models/gen_items.py <output folder>
"""
import sys, os, math
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import kit
from kit import box, bar, tube, slab, tface, face, reset, save, FLAT, WHITE, ORANGE, YELLOW, GREY, LGREY, DGREY, BLACK, CYAN, BRIGHT, RED

def grip(top=(0.035, 0.0, 0.0), bottom=(0.07, -0.13, 0.0)):
    bar(top, bottom, 0.042, DGREY)
    bar((bottom[0] - 0.005, bottom[1] + 0.004, 0), (bottom[0] + 0.012, bottom[1] - 0.012, 0), 0.05, BLACK)       # grip end cap

def grapple_item():
    grip()
    box(-0.012, 0.004, -0.055, 0.0, -0.006, 0.006, ORANGE)                                   # trigger
    bar((-0.05, -0.065, 0), (0.035, -0.07, 0), 0.012, DGREY)                                  # trigger guard
    box(-0.23, 0.10, 0.0, 0.085, -0.045, 0.045, DGREY)                                       # launcher body
    box(-0.20, 0.08, 0.085, 0.10, -0.03, 0.03, LGREY)                                        # top rail
    box(-0.06, -0.035, 0.10, 0.13, -0.012, 0.012, GREY)                                      # sight post
    box(-0.055, -0.04, 0.122, 0.132, -0.006, 0.006, CYAN)                                    # sight dot
    box(0.10, 0.145, -0.01, 0.095, -0.05, 0.05, ORANGE)                                      # back pad
    box(-0.20, 0.06, 0.02, 0.06, 0.045, 0.05, ORANGE)                                        # side stripes
    box(-0.20, 0.06, 0.02, 0.06, -0.05, -0.045, ORANGE)
    tube((-0.23, 0.045, 0), (-0.42, 0.045, 0), 0.032, 12, GREY)                               # barrel
    tube((-0.40, 0.045, 0), (-0.44, 0.045, 0), 0.041, 12, ORANGE)                             # muzzle ring
    tube((-0.44, 0.045, 0), (-0.50, 0.045, 0), 0.016, 8, LGREY, r1=0.0)                       # hook spike
    for k in range(3):                                                                         # three prongs
        a = 2 * math.pi * k / 3 + math.pi / 2
        cy, cz = math.cos(a), math.sin(a)
        base = (-0.455, 0.045 + 0.012 * cy, 0.012 * cz)
        knee = (-0.475, 0.045 + 0.05 * cy, 0.05 * cz)
        tip = (-0.44, 0.045 + 0.07 * cy, 0.07 * cz)
        bar(base, knee, 0.013, YELLOW)
        bar(knee, tip, 0.012, YELLOW, w1=0.006)
    tube((-0.06, 0.045, 0.045), (-0.06, 0.045, 0.085), 0.042, 14, YELLOW)                     # cable spool
    tube((-0.06, 0.045, 0.05), (-0.06, 0.045, 0.08), 0.046, 14, BLACK, cap0=False, cap1=False)  # wound cable
    tube((-0.06, 0.045, 0.085), (-0.06, 0.045, 0.092), 0.016, 8, DGREY)                       # spool hub

def glider_item():
    grip((0.0, 0.0, 0.0), (0.02, -0.12, 0.0))
    bar((0.0, 0.0, 0.0), (-0.01, 0.13, 0.0), 0.03, GREY)                                       # mast
    box(-0.03, 0.02, 0.10, 0.13, -0.02, 0.02, ORANGE)                                          # hinge block
    nose, tl, tr, tail = (-0.32, 0.0), (0.12, 0.38), (0.12, -0.38), (0.03, 0.0)
    slab([nose, tl, tail, tr], 0.135, 0.145, ORANGE, WHITE, GREY)                                # the wing
    slab([(-0.10, 0.0), (0.06, 0.16), (0.02, 0.0), (0.06, -0.16)], 0.145, 0.150, YELLOW, WHITE, GREY)   # centre panel
    for t in (tl, tr):                                                                          # leading-edge spars
        bar((nose[0], 0.15, nose[1]), (t[0], 0.15, t[1]), 0.016, LGREY)
    bar((nose[0], 0.15, 0), (0.08, 0.15, 0), 0.02, DGREY)                                       # keel
    for s in (1, -1):                                                                           # wingtip fins
        z = 0.37 * s
        slab([(0.07, z - 0.006 * s), (0.13, z - 0.006 * s), (0.13, z + 0.006 * s), (0.07, z + 0.006 * s)], 0.145, 0.20, CYAN, CYAN, CYAN)
        bar((0.02, 0.135, 0.18 * s), (0.0, 0.05, 0.02 * s), 0.008, DGREY)                       # bracing struts
    tube((0.09, 0.15, 0), (0.15, 0.15, 0), 0.012, 6, BRIGHT)                                    # tail light

def range_item():
    grip((0.0, 0.0, 0.0), (0.025, -0.11, 0.0))
    box(-0.16, 0.06, 0.0, 0.085, -0.065, 0.065, DGREY)                                          # body
    box(-0.15, 0.05, 0.085, 0.095, -0.055, 0.055, LGREY)                                        # top plate
    box(-0.05, -0.02, 0.095, 0.11, -0.015, 0.015, ORANGE)                                       # measure button
    for z in (0.033, -0.033):
        tube((-0.16, 0.05, z), (-0.215, 0.05, z), 0.026, 12, BLACK)                              # lens tubes
        tube((-0.215, 0.05, z), (-0.219, 0.05, z), 0.021, 12, CYAN)                              # lenses
    tube((-0.16, 0.017, 0), (-0.20, 0.017, 0), 0.011, 8, GREY)                                   # laser emitter
    tube((-0.20, 0.017, 0), (-0.204, 0.017, 0), 0.008, 8, RED)
    box(0.06, 0.064, 0.015, 0.075, -0.05, 0.05, BLACK)                                           # display bezel
    box(0.064, 0.066, 0.022, 0.068, -0.043, 0.043, BRIGHT)                                       # glowing display
    box(-0.12, 0.02, 0.03, 0.06, 0.065, 0.071, ORANGE)                                           # side grips
    box(-0.12, 0.02, 0.03, 0.06, -0.071, -0.065, ORANGE)

if __name__ == '__main__':
    kit.set_out(sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, 'out'))
    reset()
    grapple_item(); save('MgGrappleItem')
    glider_item(); save('MgGliderItem')
    range_item(); save('MgRangeItem')
