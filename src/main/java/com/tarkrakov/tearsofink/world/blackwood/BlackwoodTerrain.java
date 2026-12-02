package com.tarkrakov.tearsofink.world.blackwood;

import net.minecraft.util.Mth;

import static com.tarkrakov.tearsofink.world.blackwood.BlackwoodPlan.ARENA_BACK;
import static com.tarkrakov.tearsofink.world.blackwood.BlackwoodPlan.ARENA_HALF;
import static com.tarkrakov.tearsofink.world.blackwood.BlackwoodPlan.INNER_END;

final class BlackwoodTerrain {
    static final int ARENA_MARGIN = 30;
    static final int WALL_MARGIN = 13;
    static final int PLANT_MARGIN = 3;
    private static final int ROAD_MARGIN = 18;
    private static final int INNER_MARGIN = 12;
    private static final double ROAD_WIDTH = 3.2;

    record Grade(int floor, double distance, double reach, double rise) {
        boolean active() { return distance < reach; }

        int height(int natural) {
            double slope = distance * rise;
            double taper = Mth.clamp(3 * (reach - distance) / reach, 0, 1);
            double adjustment = Mth.clamp(natural - floor, -slope, slope) + floor - natural;
            return natural + (int) Math.round(adjustment * taper * taper * (3 - 2 * taper));
        }
    }

    private BlackwoodTerrain() {}

    static int floor(BlackwoodPlan.Gate gate, int x, int z, int natural) {
        if (z >= ARENA_BACK) return gate.floor(x, z, natural);
        if (z < gate.joinZ()) return Integer.MIN_VALUE;
        double t = gate.approachProgress(z);
        return Math.abs(x - gate.approachAxis(t)) <= roadHalfWidth(gate, t) ? roadY(gate, t) : Integer.MIN_VALUE;
    }

    static Grade shoulder(BlackwoodPlan.Gate gate, int x, int z, int natural) {
        int y = gate.piece().origin().getY() - 1;
        int side = Math.abs(x - 40);
        if (z >= 0) {
            if (z > INNER_END + INNER_MARGIN || side > 8 + INNER_MARGIN) return null;
            // Fade out at the end of the interior path as well as at its sides.
            int along = Math.max(0, z - INNER_END);
            int width = z > 22 ? 4 : z >= 8 && z <= 15 ? 8 : 6;
            double distance = distance(side - width, along);
            int reach = Math.max(0, z - 22);
            return distance >= INNER_MARGIN + PLANT_MARGIN ? null :
                    new Grade(y + Mth.clamp(natural - y, -reach / 3, reach / 3), distance, INNER_MARGIN, 1.15);
        }
        double arena = distance(side - ARENA_HALF, ARENA_BACK - z);
        Grade grade = arena < ARENA_MARGIN + PLANT_MARGIN ? new Grade(y, arena, ARENA_MARGIN, 1.15) : null;
        if (z < ARENA_BACK && z >= gate.joinZ()) {
            double t = gate.approachProgress(z);
            double road = Math.max(0, Math.abs(x - gate.approachAxis(t)) * ROAD_WIDTH / roadHalfWidth(gate, t) - ROAD_WIDTH);
            double margin = Math.min(ROAD_MARGIN, Math.max(2, (z - gate.joinZ()) * 0.8));
            if (road < margin + PLANT_MARGIN && (grade == null || road < margin && (!grade.active() || road < grade.distance))) {
                return new Grade(roadY(gate, t), road, margin, 1.1);
            }
        }
        return grade;
    }

    static Grade foundation(BlackwoodTemplates templates, BlackwoodPlan.Piece piece, int x, int z) {
        int distance = templates.foundationDistance(piece, x, z);
        return distance < WALL_MARGIN ? new Grade(piece.origin().getY() - 1, distance, WALL_MARGIN, 1.45) : null;
    }

    private static double distance(int side, int along) {
        if (side <= 0) return Math.max(0, along);
        return along <= 0 ? side : Math.hypot(side, along);
    }

    static double roadHalfWidth(BlackwoodPlan.Gate gate, double t) {
        double tangent = 2 * t * (gate.joinX() - 40) / (ARENA_BACK - gate.joinZ());
        return ROAD_WIDTH * Math.sqrt(1 + tangent * tangent);
    }

    private static int roadY(BlackwoodPlan.Gate gate, double t) {
        return (int) Math.round(Mth.lerp(t, gate.piece().origin().getY() - 1, gate.joinY()));
    }
}
