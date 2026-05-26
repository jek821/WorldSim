import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

public enum EntityType {
    BASIC("assets/stickman.png", 1, 2),
    TREE("assets/tree.png", 2, 4);



    public final String imagePath;
    public final int widthTiles;
    public final int heightTiles;
    private BufferedImage cachedImage;



    EntityType(String imagePath, int widthTiles, int heightTiles) {
        this.imagePath = imagePath;
        this.widthTiles = widthTiles;
        this.heightTiles = heightTiles;
    }

    public BufferedImage LoadImage() throws IOException {
        if (cachedImage == null) {
            cachedImage = ImageIO.read(new File(imagePath));
            if (cachedImage == null) throw new IOException("Could not read image: " + imagePath);
        }
        return cachedImage;
    }



}


