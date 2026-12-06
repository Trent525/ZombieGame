import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import javax.imageio.ImageIO;
import java.util.Arrays;
import java.util.List;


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

    private static boolean pause = false;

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


        ButtonPad.add(new JLabel());
        ButtonPad.add(new JLabel());
        ButtonPad.add(new JLabel());

        ButtonPad.add(new JLabel());
        ButtonPad.add(new JLabel());
        ButtonPad.add(A);

        ButtonPad.add(new JLabel());
        ButtonPad.add(new JLabel());
        ButtonPad.add(new JLabel());


        addKeyListener(this);
        setVisible(true);
        createTextures();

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

            // Calculate height of vertical wall stripe to draw on screen
            int lineHeight = (int) (HEIGHT / perpWallDist);
            int drawStart = Math.max(0, -lineHeight / 2 + HEIGHT / 2);
            int drawEnd = Math.min(HEIGHT - 1, lineHeight / 2 + HEIGHT / 2);

            // 5. Texture Mapping Calculations
            int texNum = map[mapX][mapY];

            // Exact fractional position where the ray hit the wall (0.0 to 1.0)
            double wallX = (side == 0) ? (posY + perpWallDist * rayDirY) : (posX + perpWallDist * rayDirX);
            wallX -= Math.floor(wallX);

            if (map[mapX][mapY] == DOOR_ID) {
                wallX -= doorOffset[mapX][mapX];
            }

            // X-coordinate on the texture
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
    }

    private boolean canWalk(int x, int y) {
        if (map[x][y] == 0) return true;
        if (map[x][y] == DOOR_ID && doorOffset[x][y] > 0.8) return true;
        return false;
    }

    private void update(double dt) {
        double moveSpeed = 3.5 * dt;
        double rotSpeed = 2.5 * dt;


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
            if (g != null) {
                g.drawImage(screenBuffer, 0, 0, null);
                g.dispose();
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

    @Override
    public void keyTyped(KeyEvent e) {
    }

    public static void main(String[] args) {
        new Raycaster();
    }
}

