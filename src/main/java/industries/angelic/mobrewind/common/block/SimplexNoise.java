package industries.angelic.mobrewind.common.block;

/** 3D simplex noise, after Stefan Gustavson's public-domain reference: -1 to 1, smooth, a feature a unit wide. */
final class SimplexNoise {

    private static final int[][] GRAD = { { 1, 1, 0 }, { -1, 1, 0 }, { 1, -1, 0 }, { -1, -1, 0 }, { 1, 0, 1 },
        { -1, 0, 1 }, { 1, 0, -1 }, { -1, 0, -1 }, { 0, 1, 1 }, { 0, -1, 1 }, { 0, 1, -1 }, { 0, -1, -1 } };
    private static final short[] PERM = new short[512];

    static {
        short[] p = { 151, 160, 137, 91, 90, 15, 131, 13, 201, 95, 96, 53, 194, 233, 7, 225, 140, 36, 103, 30, 69, 142,
            8, 99, 37, 240, 21, 10, 23, 190, 6, 148, 247, 120, 234, 75, 0, 26, 197, 62, 94, 252, 219, 203, 117, 35, 11,
            32, 57, 177, 33, 88, 237, 149, 56, 87, 174, 20, 125, 136, 171, 168, 68, 175, 74, 165, 71, 134, 139, 48, 27,
            166, 77, 146, 158, 231, 83, 111, 229, 122, 60, 211, 133, 230, 220, 105, 92, 41, 55, 46, 245, 40, 244, 102,
            143, 54, 65, 25, 63, 161, 1, 216, 80, 73, 209, 76, 132, 187, 208, 89, 18, 169, 200, 196, 135, 130, 116, 188,
            159, 86, 164, 100, 109, 198, 173, 186, 3, 64, 52, 217, 226, 250, 124, 123, 5, 202, 38, 147, 118, 126, 255,
            82, 85, 212, 207, 206, 59, 227, 47, 16, 58, 17, 182, 189, 28, 42, 223, 183, 170, 213, 119, 248, 152, 2, 44,
            154, 163, 70, 221, 153, 101, 155, 167, 43, 172, 9, 129, 22, 39, 253, 19, 98, 108, 110, 79, 113, 224, 232,
            178, 185, 112, 104, 218, 246, 97, 228, 251, 34, 242, 193, 238, 210, 144, 12, 191, 179, 162, 241, 81, 51,
            145, 235, 249, 14, 239, 107, 49, 192, 214, 31, 181, 199, 106, 157, 184, 84, 204, 176, 115, 121, 50, 45, 127,
            4, 150, 254, 138, 236, 205, 93, 222, 114, 67, 29, 24, 72, 243, 141, 128, 195, 78, 66, 215, 61, 156, 180 };
        for (int i = 0; i < 512; i++) PERM[i] = p[i & 255];
    }

    private SimplexNoise() {}

    private static double dot(int[] g, double x, double y, double z) {
        return g[0] * x + g[1] * y + g[2] * z;
    }

    static double noise(double xin, double yin, double zin) {
        final double f3 = 1.0 / 3.0, g3 = 1.0 / 6.0;
        double s = (xin + yin + zin) * f3;
        int i = (int) Math.floor(xin + s), j = (int) Math.floor(yin + s), k = (int) Math.floor(zin + s);
        double t = (i + j + k) * g3;
        double x0 = xin - (i - t), y0 = yin - (j - t), z0 = zin - (k - t);
        int i1, j1, k1, i2, j2, k2;
        if (x0 >= y0) {
            if (y0 >= z0) {
                i1 = 1;
                j1 = 0;
                k1 = 0;
                i2 = 1;
                j2 = 1;
                k2 = 0;
            } else if (x0 >= z0) {
                i1 = 1;
                j1 = 0;
                k1 = 0;
                i2 = 1;
                j2 = 0;
                k2 = 1;
            } else {
                i1 = 0;
                j1 = 0;
                k1 = 1;
                i2 = 1;
                j2 = 0;
                k2 = 1;
            }
        } else if (y0 < z0) {
            i1 = 0;
            j1 = 0;
            k1 = 1;
            i2 = 0;
            j2 = 1;
            k2 = 1;
        } else if (x0 < z0) {
            i1 = 0;
            j1 = 1;
            k1 = 0;
            i2 = 0;
            j2 = 1;
            k2 = 1;
        } else {
            i1 = 0;
            j1 = 1;
            k1 = 0;
            i2 = 1;
            j2 = 1;
            k2 = 0;
        }
        double x1 = x0 - i1 + g3, y1 = y0 - j1 + g3, z1 = z0 - k1 + g3;
        double x2 = x0 - i2 + 2 * g3, y2 = y0 - j2 + 2 * g3, z2 = z0 - k2 + 2 * g3;
        double x3 = x0 - 1 + 3 * g3, y3 = y0 - 1 + 3 * g3, z3 = z0 - 1 + 3 * g3;
        int ii = i & 255, jj = j & 255, kk = k & 255;
        double n = corner(x0, y0, z0, PERM[ii + PERM[jj + PERM[kk]]] % 12)
            + corner(x1, y1, z1, PERM[ii + i1 + PERM[jj + j1 + PERM[kk + k1]]] % 12)
            + corner(x2, y2, z2, PERM[ii + i2 + PERM[jj + j2 + PERM[kk + k2]]] % 12)
            + corner(x3, y3, z3, PERM[ii + 1 + PERM[jj + 1 + PERM[kk + 1]]] % 12);
        return 32 * n;
    }

    private static double corner(double x, double y, double z, int g) {
        double t = .6 - x * x - y * y - z * z;
        if (t < 0) return 0;
        t *= t;
        return t * t * dot(GRAD[g], x, y, z);
    }
}
