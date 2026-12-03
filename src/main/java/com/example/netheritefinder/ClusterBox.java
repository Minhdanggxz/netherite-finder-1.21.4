package com.example.netheritefinder;

/** Hop bao 1 cum debris. exposed = cum co it nhat 1 mat tiep xuc khong khi/chat long. */
public record ClusterBox(int minX, int minY, int minZ, int maxX, int maxY, int maxZ,
                         boolean exposed, int count) {

    public double centerX() { return (minX + maxX + 1) / 2.0; }
    public double centerY() { return (minY + maxY + 1) / 2.0; }
    public double centerZ() { return (minZ + maxZ + 1) / 2.0; }

    public double distSq(double x, double y, double z) {
        double dx = centerX() - x, dy = centerY() - y, dz = centerZ() - z;
        return dx * dx + dy * dy + dz * dz;
    }
}
