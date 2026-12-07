import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import javax.imageio.ImageIO;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;



public class Raycaster extends JFrame implements Runnable, KeyListener {

    //Icon
    ImageIcon icon = new ImageIcon("/textures/backGrounds/Icon.png");
    // Screen dimensions
    private static final int WIDTH = 800;
    private static final int HEIGHT = 600;
    private static final int TEX_SIZE = 64;
    private static final int GAMELAYOUTHEIGHT = 300;

    private static final int FOG_COLOR = 0x101216;
    private static final double FOG_START = -3.0;
    private static final double FOG_END = 7.0;
    private static int BULLETS = 20;

    private final double[] zBuffer = new double[WIDTH];

    private static boolean pause = false;

    //playerStats
    private int playerHP = 100;
    private int maxHP = 100;
    private int wave = 1;
    private double damageFlash = 0.0; // flashes red when bitten
    private boolean gameOver = false;


    // 2D Grid Map (0 = empty space, 1-3 = different wall textures)
    private final int[][] map = {
            {1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1},
            {1, 0, 0, 0, 4, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 1},
            {1, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 1},
            {1, 0, 0, 0, 1, 0, 0, 0, 0, 4, 0, 0, 0, 0, 0, 1},
            {1, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 1},
            {1, 1, 1, 1, 1, 1, 0, 0, 1, 1, 1, 1, 1, 4, 1, 1},
            {1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0, 1},
            {1, 0, 3, 0, 3, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0, 1},
            {1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0, 1},
            {1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1}
    };

    private final int[][] floorMap = {
            {1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1},
            {1, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 1},
            {1, 3, 2, 2, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 1},
            {1, 3, 2, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 1},
            {1, 3, 2, 3, 3, 3, 2, 2, 3, 3, 3, 3, 3, 3, 3, 1},
            {1, 3, 3, 3, 3, 3, 2, 2, 3, 3, 3, 3, 3, 3, 3, 1},
            {1, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 1},
            {1, 3, 3, 3, 3, 3, 3, 3, 3, 2, 3, 2, 3, 2, 3, 1},
            {1, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 1},
            {1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1}
    };

    private final int[][] ceilingMap = {
            {1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1},
            {1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 1},
            {1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 1},
            {1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 1},
            {1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 1},
            {1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 1},
            {1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 1},
            {1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 1},
            {1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 1},
            {1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1}
    };

    private static final int DOOR_ID = 4;

    //how open the door is (0.0 closed, 1 fully open)
    private final double[][] doorOffset = new double[map.length][map[0].length];

    //tracks door movement 0 stopped, 1 opening, -1 closing
    private final int[][] doorState = new int[map.length][map[0].length];

    // Player position, direction vector, and camera plane vector
    private double posX = 3.5, posY = 5.5;
    private double dirX = 1.0, dirY = 0.0;
    private double planeX = 0.0, planeY = 0.66; // 0.66 gives ~66 degree FOV

    // Framebuffer & Textures
    private final BufferedImage screenBuffer;
    private final int[] pixels;

    private static class TextureInfo {
        String path;
        String name;

        TextureInfo(String path, String name) {
            this.path = path;
            this.name = name;
        }
    }

    private final List<int[]> textures = new ArrayList<>();
    private final int[] zombieTexture = new int[TEX_SIZE * TEX_SIZE];


    // Input states
    private boolean up, down, rotLeft, rotRight;

    private final JPanel gameScreen = new JPanel();

    public Raycaster() {

        setTitle("Zombies");
        setIconImage(icon.getImage());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        setLayout(new BorderLayout());


        gameScreen.setPreferredSize(new Dimension(WIDTH, HEIGHT));
        add(gameScreen, BorderLayout.CENTER);

        JPanel GamePad = new JPanel(new BorderLayout());
        GamePad.setBackground(Color.DARK_GRAY);
        GamePad.setPreferredSize(new Dimension(WIDTH, GAMELAYOUTHEIGHT));
        add(GamePad, BorderLayout.SOUTH);



        JPanel DPAD = new JPanel();
        DPAD.setBackground(Color.BLACK);
        DPAD.setPreferredSize(new Dimension(300, 300));
        GamePad.add(DPAD, BorderLayout.WEST);
        DPAD.setLayout(new GridLayout(3, 3));

        //DPAD Buttons
        JButton Forward = createControlButton("Forward", () -> up = true, () -> up = false);
        JButton Backward = createControlButton("Backward", () -> down = true, () -> down = false);
        JButton Right = createControlButton("Right", () -> rotRight = true, () -> rotRight = false);
        JButton Left = createControlButton("Left", () -> rotLeft = true, () -> rotLeft = false);
        JButton Pause = createToggleButton("Pause", () -> pause = !pause);

        DPAD.add(new JLabel());
        DPAD.add(Forward);
        DPAD.add(new JLabel());

        DPAD.add(Left);
        DPAD.add(new JLabel());
        DPAD.add(Right);

        DPAD.add(new JLabel());
        DPAD.add(Backward);
        DPAD.add(new JLabel());

        JPanel PausePad = new JPanel();
        PausePad.setBackground(Color.DARK_GRAY);
        GamePad.add(PausePad, BorderLayout.CENTER);
        PausePad.setPreferredSize(new Dimension(200, 300));
        PausePad.setLayout(new GridLayout(3, 0));

        // Create direct pixel array for ultra-fast rendering
        screenBuffer = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        pixels = ((DataBufferInt) screenBuffer.getRaster().getDataBuffer()).getData();


        PausePad.add(Pause);
        PausePad.add(new JLabel());
        PausePad.add(new JLabel());


        JPanel ButtonPad = new JPanel(new BorderLayout());
        ButtonPad.setBackground(Color.BLACK);
        ButtonPad.setPreferredSize(new Dimension(300, 300));
        ButtonPad.setLayout(new GridLayout(3, 3));
        GamePad.add(ButtonPad, BorderLayout.EAST);


        JButton A = createToggleButton("A", () -> Interact());
        JButton B = createToggleButton("B", () -> fireBullets());


        ButtonPad.add(new JLabel());
        ButtonPad.add(new JLabel());
        ButtonPad.add(new JLabel());

        ButtonPad.add(new JLabel());
        ButtonPad.add(new JLabel());
        ButtonPad.add(A);

        ButtonPad.add(new JLabel());
        ButtonPad.add(B);
        ButtonPad.add(new JLabel());


        addKeyListener(this);
        setVisible(true);
        createTextures();

        SpawnZombies spawner = new SpawnZombies();
        spawner.SpawnWave(5, posX, posY, FOG_END * 2, map, zombies);

        pack();
        setLocationRelativeTo(null);

        new Thread(this).start();
    }

    private JButton createControlButton(String label, Runnable onPress, Runnable onRelease) {
        JButton button = new JButton(label);
        button.setFocusable(false); // Prevents the button from stealing keyboard focus!

        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                onPress.run();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                onRelease.run();
            }
        });
        return button;
    }

    private JButton createToggleButton(String label, Runnable onPress) {
        JButton button = new JButton(label);
        button.setFocusable(false); // Prevents the button from stealing keyboard focus!

        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                onPress.run();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
            }
        });
        return button;
    }


    private void createTextures() {
        List<TextureInfo> textureList = List.of(
                new TextureInfo("/textures/stationary/Stone.png", "Stone Wall"),
                new TextureInfo("/textures/stationary/Brick.png", "Brick Wall"),
                new TextureInfo("/textures/stationary/TileFloor.png", "Tiled Floor")

        );

        //Empty Space
        textures.add(new int[TEX_SIZE * TEX_SIZE]);

        for (TextureInfo info : textureList) {
            int[] pixelData = new int[TEX_SIZE * TEX_SIZE];
            try {
                var stream = getClass().getResourceAsStream(info.path);
                if (stream == null) {
                    throw new IllegalArgumentException("Texture not found: " + info.path);
                }
                BufferedImage img = ImageIO.read(stream);
                img.getRGB(0, 0, TEX_SIZE, TEX_SIZE, pixelData, 0, TEX_SIZE);
            } catch (Exception e) {
                System.err.println("Failed to load [" + info.name + "]: " + e.getMessage());
                Arrays.fill(pixelData, 0xFF08E8);
            }
            textures.add(pixelData);
        }
        // loads zombie texture
        try {
            var stream = getClass().getResourceAsStream("/textures/entity/Zombie.png");
            if (stream == null) throw new IllegalArgumentException("Zombie tex not found");
            BufferedImage rawImg = ImageIO.read(stream);

            // Resize to 64x64
            BufferedImage scaledImg = new BufferedImage(TEX_SIZE, TEX_SIZE, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = scaledImg.createGraphics();
            g.drawImage(rawImg, 0, 0, TEX_SIZE, TEX_SIZE, null);
            g.dispose();

            scaledImg.getRGB(0, 0, TEX_SIZE, TEX_SIZE, zombieTexture, 0, TEX_SIZE);
        } catch (Exception e) {
            System.err.println("Failed to load Zombie.png: " + e.getMessage());
            Arrays.fill(zombieTexture, 0xFF228833); // Fallback solid green if missing
        }


    }

    private int applyFog(int color, double distance) {
        double fogFactor = (distance - FOG_START) / (FOG_END - FOG_START);
        fogFactor = Math.max(0.0, Math.min(1.0, fogFactor));


        //& 0xFF keeps everything to the right of the last F, everything else is lost.
        // color >> 16 moves the color 16 bits to the right.
        // color << 16 moves the color 16 bits to the left.
        int r1 = (color >> 16) & 0xFF;
        int g1 = (color >> 8) & 0xFF;
        int b1 = color & 0xFF;

        int r2 = (FOG_COLOR >> 16) & 0xFF;
        int g2 = (FOG_COLOR >> 8) & 0xFF;
        int b2 = FOG_COLOR & 0xFF;

        int r = (int) (r1 + (r2 - r1) * fogFactor);
        int g = (int) (g1 + (g2 - g1) * fogFactor);
        int b = (int) (b1 + (b2 - b1) * fogFactor);

        return (r << 16) | (g << 8) | b;


    }


    private void render() {
        // 1. Draw Ceiling (top half) and Floor (bottom half)
        for (int y = HEIGHT / 2 + 1; y < HEIGHT; y++) {

            double rayDirX0 = dirX - planeX;
            double rayDirY0 = dirY - planeY;
            double rayDirX1 = dirX + planeX;
            double rayDirY1 = dirY + planeY;

            //current Y pos compaired to the center of the screen
            int p = y - HEIGHT / 2;

            // vertical pos of camera 0.5 being at center
            double posZ = 0.5 * HEIGHT;

            // horizontal distance from camera to floor row
            //I think this is slope?
            double rowDistance = posZ / p;

            double floorStepX = rowDistance * (rayDirX1 - rayDirX0) / WIDTH;
            double floorStepY = rowDistance * (rayDirY1 - rayDirY0) / WIDTH;

            double floorX = posX + rowDistance * rayDirX0;
            double floorY = posY + rowDistance * rayDirY0;


            for (int x = 0; x < WIDTH; x++) {

                //whole numbers = grid squares on floor / ceiling maps
                int cellX = (int) floorX;
                int cellY = (int) floorY;

                //fraction remainder = specific pixel inside the tiles texture
                int tx = (int) (TEX_SIZE * (floorX - cellX)) & (TEX_SIZE - 1);
                int ty = (int) (TEX_SIZE * (floorY - cellY)) & (TEX_SIZE - 1);

                //step right for next pixel
                floorX += floorStepX;
                floorY += floorStepY;

                //check if (x, y) of texture is in map
                int floorTexID = 0;
                int ceilingTexID = 0;
                if (cellX >= 0 && cellX < floorMap.length && cellY >= 0 && cellY < floorMap[0].length) {
                    floorTexID = floorMap[cellX][cellY];
                    ceilingTexID = ceilingMap[cellX][cellY];
                }

                //texture check
                int safeFloorTex = (floorTexID >= 0 && floorTexID < textures.size()) ? floorTexID : 0;
                int safeCeilingTex = (ceilingTexID >= 0 && ceilingTexID < textures.size()) ? ceilingTexID : 0;

                //make floor textures
                int floorColor = textures.get(safeFloorTex)[TEX_SIZE * ty + tx];
                floorColor = applyFog(floorColor, rowDistance);
                pixels[y * WIDTH + x] = floorColor;

                //make ceiling textures
                int ceilingColor = textures.get(safeCeilingTex)[TEX_SIZE * ty + tx];
                ceilingColor = (ceilingColor >> 1) & 0x7F7F7F;
                ceilingColor = applyFog(ceilingColor, rowDistance);
                pixels[(HEIGHT - y - 1) * WIDTH + x] = ceilingColor;


            }


        }


        // 2. Cast one ray per vertical screen column
        for (int x = 0; x < WIDTH; x++) {
            // Calculate ray position and direction in camera space (-1 to +1)
            double cameraX = 2.0 * x / WIDTH - 1.0;
            double rayDirX = dirX + planeX * cameraX;
            double rayDirY = dirY + planeY * cameraX;

            // Current map grid square
            int mapX = (int) posX;
            int mapY = (int) posY;

            // Distance ray travels from one grid side to the next
            double deltaDistX = (rayDirX == 0) ? 1e30 : Math.abs(1.0 / rayDirX);
            double deltaDistY = (rayDirY == 0) ? 1e30 : Math.abs(1.0 / rayDirY);

            double sideDistX, sideDistY;
            int stepX, stepY;

            // Calculate step direction and initial sideDist
            if (rayDirX < 0) {
                stepX = -1;
                sideDistX = (posX - mapX) * deltaDistX;
            } else {
                stepX = 1;
                sideDistX = (mapX + 1.0 - posX) * deltaDistX;
            }
            if (rayDirY < 0) {
                stepY = -1;
                sideDistY = (posY - mapY) * deltaDistY;
            } else {
                stepY = 1;
                sideDistY = (mapY + 1.0 - posY) * deltaDistY;
            }

            // 3. DDA (Digital Differential Analysis) loop to find wall hit
            boolean hit = false;
            int side = 0; // 0 = X-side (East/West), 1 = Y-side (North/South)
            while (!hit) {
                if (sideDistX < sideDistY) {
                    sideDistX += deltaDistX;
                    mapX += stepX;
                    side = 0;
                } else {
                    sideDistY += deltaDistY;
                    mapY += stepY;
                    side = 1;
                }
                int tile = map[mapX][mapY];

                if (tile == DOOR_ID) {

                    double distToDoor = (side == 0)
                            ? (sideDistX - deltaDistX * 0.5)
                            : (sideDistY - deltaDistY * 0.5);


                    double distToSideWall = (side == 0) ? sideDistY : sideDistX;
                    // checks where the ray hits
                    if (distToDoor < distToSideWall) {
                        double hitPos = (side == 0)
                                ? (posY + distToDoor * rayDirY)
                                : (posX + distToDoor * rayDirX);
                        hitPos -= Math.floor(hitPos);

                        //Stops the ray if it hits the door
                        if (hitPos >= doorOffset[mapX][mapY]) {

                            if (side == 0) sideDistX += deltaDistX * 0.5;
                            else sideDistY += deltaDistY * 0.5;
                            hit = true;
                        }
                    }


                }
                if (tile > 0 && tile != 4) hit = true;
            }

            // 4. Calculate perpendicular distance (prevents fisheye distortion)
            double perpWallDist = (side == 0) ? (sideDistX - deltaDistX) : (sideDistY - deltaDistY);
            zBuffer[x] = perpWallDist; // hides sprites if behind wall

            // Calculate height of vertical wall stripe to draw on screen
            int lineHeight = (int) (HEIGHT / perpWallDist);
            int drawStart = Math.max(0, -lineHeight / 2 + HEIGHT / 2);
            int drawEnd = Math.min(HEIGHT - 1, lineHeight / 2 + HEIGHT / 2);

            // Texture Mapping Calculations
            int texNum = map[mapX][mapY];

            // Exact position where the ray hit the wall (0.0 to 1.0)
            double wallX = (side == 0) ? (posY + perpWallDist * rayDirY) : (posX + perpWallDist * rayDirX);
            wallX -= Math.floor(wallX);

            if (map[mapX][mapY] == DOOR_ID) {
                wallX -= doorOffset[mapX][mapX];
            }

            // X coordinate on the texture
            int texX = (int) (wallX * TEX_SIZE);
            if (side == 0 && rayDirX > 0) texX = TEX_SIZE - texX - 1;
            if (side == 1 && rayDirY < 0) texX = TEX_SIZE - texX - 1;

            // How much to increase texture Y-coordinate per screen pixel
            double step = 1.0 * TEX_SIZE / lineHeight;
            double texPos = (drawStart - HEIGHT / 2.0 + lineHeight / 2.0) * step;


            int safeTexNum = (texNum < textures.size()) ? texNum : 0;
            for (int y = drawStart; y <= drawEnd; y++) {
                int texY = (int) texPos & (TEX_SIZE - 1);
                texPos += step;

                int color = textures.get(safeTexNum)[TEX_SIZE * texY + texX];

                // Darken Y-sides slightly for simple pseudo-lighting/depth  !BIT-SHIFTING!
                if (side == 1) {
                    color = (color >> 1) & 0x7F7F7F;
                }
                color = applyFog(color, perpWallDist);
                pixels[y * WIDTH + x] = color;



            }


        }
        List<Zombie> sortedZombies = new ArrayList<>(zombies);
        sortedZombies.sort((z1, z2) -> Double.compare(
                Math.hypot(posX - z2.x, posY - z2.y),
                Math.hypot(posX - z1.x, posY - z1.y)
        ));

        for (Zombie z : sortedZombies) {
            double spriteX = z.x - posX;
            double spriteY = z.y - posY;

            double invDet = 1.0 / (planeX * dirY - dirX * planeY);
            double transformX = invDet * (dirY * spriteX - dirX * spriteY);
            double transformY = invDet * (-planeY * spriteX + planeX * spriteY);

            if (transformY <= 0.2) continue;

            int spriteScreenX = (int) ((WIDTH / 2.0) * (1.0 + transformX / transformY));
            int spriteHeight = Math.abs((int) (HEIGHT / transformY * 0.85));
            int spriteWidth = Math.abs((int) (HEIGHT / transformY * 0.45));

            // ---> YOUR SNIPPET GOES RIGHT HERE <---
            int drawStartY = Math.max(0, -spriteHeight / 2 + HEIGHT / 2);
            int drawEndY = Math.min(HEIGHT - 1, spriteHeight / 2 + HEIGHT / 2);
            int drawStartX = Math.max(0, -spriteWidth / 2 + spriteScreenX);
            int drawEndX = Math.min(WIDTH - 1, spriteWidth / 2 + spriteScreenX);

            for (int stripe = drawStartX; stripe < drawEndX; stripe++) {
                // Calculate horizontal texture pixel (0-63)
                int texX = (int) (256 * (stripe - (-spriteWidth / 2 + spriteScreenX)) * TEX_SIZE / spriteWidth) / 256;

                if (transformY > 0 && stripe >= 0 && stripe < WIDTH && transformY < zBuffer[stripe]) {
                    for (int y = drawStartY; y < drawEndY; y++) {
                        int d = (y) * 256 - HEIGHT * 128 + spriteHeight * 128;
                        int texY = ((d * TEX_SIZE) / spriteHeight) / 256;

                        int color = zombieTexture[TEX_SIZE * texY + texX];

                        // Check transparency: top 8 bits (>>> 24) are Alpha. If 0, pixel is invisible!
                        if ((color >>> 24) != 0) {
                            // Flash red tint if zombie is hurt (hp < 3)
                            if (z.hp < 3) {
                                color = (color & 0xFF0000) | ((color & 0x00FFFF) >> 1);
                            }
                            pixels[y * WIDTH + stripe] = applyFog(color & 0x00FFFFFF, transformY);
                        }
                    }
                }
            }
        }

        for (Bullet b : bullets) {

            //pos on camera
            double spriteX = b.x - posX;
            double spriteY = b.y - posY;

            double intDet = 1.0 / (planeX * dirY - dirX * planeY);
            double transformX = intDet * (dirY * spriteX - dirX * spriteY);
            double transformY = intDet * (-planeY * spriteX + planeX * spriteY);

            if (transformY <= 1) continue;

            int spriteScreenX = (int) ((WIDTH / 2.0) * (1.0 + transformX / transformY));
            int spriteHeight = Math.abs((int) (HEIGHT / transformY * 0.25));
            int spriteWidth = spriteHeight;

            int drawStartY = Math.max(0, -spriteHeight / 2 + HEIGHT / 2);
            int drawEndY = Math.min(HEIGHT - 1, spriteHeight / 2 + HEIGHT / 2);

            int drawStartX = Math.max(0, -spriteWidth / 2 + spriteScreenX);
            int drawEndX = Math.min(WIDTH - 1, spriteWidth / 2 + spriteScreenX);

            for (int stripe = drawStartX; stripe <= drawEndX; stripe++) {

                if (transformY < zBuffer[stripe]) {

                    double nx = (stripe - (spriteScreenX - spriteWidth / 2.0)) / (spriteWidth / 2.0) - 1.0;

                    for (int y3 = drawStartY; y3 < drawEndY; y3++) {
                        double ny = (y3 - (HEIGHT / 2.0 - spriteHeight / 2.0)) / (spriteHeight / 2.0) - 1.0;

                        if (nx * nx + ny * ny <= 1) {

                            int bulletColor = applyFog(0xFFCC22, transformY);
                            pixels[y3 * WIDTH + stripe] = bulletColor;
                        }
                    }


                }
            }
        }
    }

    private boolean canWalk(int x, int y) {
        if (map[x][y] == 0) return true;
        if (map[x][y] == DOOR_ID && doorOffset[x][y] > 0.8) return true;
        return false;
    }

    private void update(double dt) {
        double moveSpeed = 3.5 * dt;
        double rotSpeed = 2.5 * dt;



        double zombieSpeed = 1.4 * dt;
        for (Zombie z : zombies) {
            double dx = posX - z.x;
            double dy = posY - z.y;
            double dist = Math.hypot(dx, dy);

            if (dist > 0.6) {
                double stepX = (dx / dist) * zombieSpeed;
                double stepY = (dy / dist) * zombieSpeed;
                if (canWalk((int) (z.x + stepX), (int) z.y)) z.x += stepX;
                if (canWalk((int) z.x, (int) (z.y + stepY))) z.y += stepY;
            }

            if (z.attackCooldown > 0) z.attackCooldown -= dt;

            if (dist <= 0.8 && z.attackCooldown <= 0) {
                playerHP = Math.max(0, playerHP - 15);
                z.attackCooldown = 1.0;
                damageFlash = 0.6;
                if (playerHP <= 0) gameOver = true;
            }
        }




        // Forward / Backward
        if (up) {
            if (canWalk((int) (posX + dirX * moveSpeed), (int) posY)) posX += dirX * moveSpeed;
            if (canWalk((int) posX, (int) (posY + dirY * moveSpeed))) posY += dirY * moveSpeed;
        }
        if (down) {
            if (canWalk((int) (posX - dirX * moveSpeed), (int) posY)) posX -= dirX * moveSpeed;
            if (canWalk((int) posX, (int) (posY - dirY * moveSpeed))) posY -= dirY * moveSpeed;
        }
        // Strafe Left / Right

        // Rotate Camera
        if (rotLeft) rotate(-rotSpeed);
        if (rotRight) rotate(rotSpeed);

        double doorSpeed = 1.5 * dt;
        for (int x = 0; x < map.length; x++) {
            for (int y = 0; y < map[x].length; y++) {
                if (doorState[x][y] == 1) {
                    doorOffset[x][y] += doorSpeed;
                    if (doorOffset[x][y] >= 1.0) {
                        doorOffset[x][y] = 1.0;
                        doorState[x][y] = 0;
                    }
                } else if (doorState[x][y] == -1) {
                    doorOffset[x][y] -= doorSpeed;
                    if (doorOffset[x][y] <= 0.0) {
                        doorOffset[x][y] = 0.0;
                        doorState[x][y] = 0;
                    }
                }
            }
        }
        for (int i = bullets.size() - 1; i >= 0; i--) {
            Bullet b = bullets.get(i);

            double nextX = b.x + b.vx * dt;
            double nextY = b.y + b.vy * dt;

            int gridX = (int) nextX;
            int gridY = (int) nextY;

            if (gridX < 0 || gridX >= map.length || gridY < 0 || gridY >= map[0].length || !canWalk(gridX, gridY)) {
                bullets.remove(i);
            } else {
                b.x = nextX;
                b.y = nextY;
            }
        }
    }

    private void rotate(double angle) {
        double oldDirX = dirX;
        dirX = dirX * Math.cos(angle) - dirY * Math.sin(angle);
        dirY = oldDirX * Math.sin(angle) + dirY * Math.cos(angle);

        double oldPlaneX = planeX;
        planeX = planeX * Math.cos(angle) - planeY * Math.sin(angle);
        planeY = oldPlaneX * Math.sin(angle) + planeY * Math.cos(angle);
    }

    @Override
    public void run() {
        long lastTime = System.nanoTime();

        while (true) {
            long now = System.nanoTime();
            double dt = (now - lastTime) / 1_000_000_000.0;
            lastTime = now;

            if(!pause) {
                update(dt);
                render();
            }

            Graphics g = gameScreen.getGraphics();
            if (!pause) {
                if (g != null) {
                    g.drawImage(screenBuffer, 0, 0, null);
                    g.dispose();
                }
            } else {
                if (g != null) {
                    g.drawImage(icon.getImage(), 0, 0, WIDTH, HEIGHT, null);
                g.dispose();}
            }
            try {
                Thread.sleep(10);
            } catch (InterruptedException ignored) {
            }
        }
    }

    public void Interact() {
        int checkX = (int) (posX + dirX);
        int checkY = (int) (posY + dirY);
        if (map[checkX][checkY] == DOOR_ID) {
            doorState[checkX][checkY] = (doorOffset[checkX][checkY] < 0.5) ? 1 : -1;
        }
    }


    @Override
    public void keyPressed(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_UP -> up = true;
            case KeyEvent.VK_DOWN -> down = true;
            case KeyEvent.VK_LEFT -> rotLeft = true;
            case KeyEvent.VK_RIGHT -> rotRight = true;
            case KeyEvent.VK_E -> Interact();
            case KeyEvent.VK_SPACE -> fireBullets();
        }
    }


    @Override
    public void keyReleased(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_UP -> up = false;
            case KeyEvent.VK_DOWN -> down = false;
            case KeyEvent.VK_LEFT -> rotLeft = false;
            case KeyEvent.VK_RIGHT -> rotRight = false;
        }
    }





    //!BULLETS!
    private static class Bullet {
        double x, y;
        double vx, vy;
        boolean alive = true;

        Bullet(double x, double y, double dirX, double dirY, double speed) {
            this.x = x;
            this.y = y;
            this.vx = dirX * speed;
            this.vy = dirY * speed;
        }
    }
    private final List<Bullet> bullets = new CopyOnWriteArrayList<>();
    public void fireBullets() {
             if (BULLETS > 0) {
                 double bulletSpeed = 12.0;
                 BULLETS -= 1;
                 bullets.add(new Bullet(posX, posY, dirX, dirY, bulletSpeed));
        }
    }

    //!ZOMBIES!

    private static class Zombie {
        double x, y;
        int hp = 3;
        double attackCooldown = 0.0;

        Zombie(double x, double y) {
            this.x = x;
            this.y = y;
        }
    }

    private final List<Zombie> zombies = new CopyOnWriteArrayList<>();

    public static class SpawnZombies {
        private final java.util.Random rand = new java.util.Random();


        public void SpawnWave(int count, double playerX, double playerY, double maxRadius, int[][] worldMap, List<Zombie> zombieList) {
            int spawned = 0;
            int attempts = 0;

            while (spawned < count && attempts < 500) {
                attempts++;
                int rx = rand.nextInt(worldMap.length);
                int ry = rand.nextInt(worldMap[0].length);

                if (worldMap[rx][ry] == 0) {
                    double distToPlayer = Math.hypot(rx + 0.5, ry + 0.5);
                    if (distToPlayer >= FOG_END && distToPlayer <= maxRadius) {
                        zombieList.add(new Zombie(rx +0.5, ry +0.5));
                        spawned++;
                    }
                }
            }
        }


    }


    @Override
    public void keyTyped(KeyEvent e) {
    }

    public static void main(String[] args) {
        new Raycaster();
    }
}

