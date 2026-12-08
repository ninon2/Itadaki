package fr.epita.equipe.itadaki.ai;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Réduit les grosses photos avant l'envoi à l'IA : Groq refuse les images de plus de 4 Mo en
 * base64, et une photo de téléphone dépasse souvent cette taille. La photo stockée reste l'originale.
 */
final class ImageCompressor {

	private static final Logger log = LoggerFactory.getLogger(ImageCompressor.class);

	/** Au-delà, on réduit : 2,5 Mo bruts font environ 3,4 Mo en base64. */
	static final int MAX_BYTES = 2_500_000;
	private static final int MAX_SIDE = 1568;
	private static final float JPEG_QUALITY = 0.85f;

	private ImageCompressor() {
	}

	static DishPhoto shrinkIfNeeded(DishPhoto photo) {
		if (photo.bytes().length <= MAX_BYTES) {
			return photo;
		}
		try {
			BufferedImage source = ImageIO.read(new ByteArrayInputStream(photo.bytes()));
			if (source == null) {
				// Format non lu par ImageIO (WebP) : on tente l'envoi tel quel.
				log.warn("Photo de {} octets non réductible ({}), envoyée telle quelle", photo.bytes().length,
						photo.contentType());
				return photo;
			}
			byte[] jpeg = toJpeg(scale(source));
			log.info("Photo réduite de {} à {} octets avant l'envoi à l'IA", photo.bytes().length, jpeg.length);
			return new DishPhoto(jpeg, "image/jpeg");
		}
		catch (IOException e) {
			log.warn("Réduction de la photo impossible, envoi tel quel", e);
			return photo;
		}
	}

	private static BufferedImage scale(BufferedImage source) {
		double ratio = Math.min(1.0, (double) MAX_SIDE / Math.max(source.getWidth(), source.getHeight()));
		int width = (int) Math.round(source.getWidth() * ratio);
		int height = (int) Math.round(source.getHeight() * ratio);
		// TYPE_INT_RGB : supprime la transparence éventuelle d'un PNG, que le JPEG ne gère pas.
		BufferedImage target = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = target.createGraphics();
		try {
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
			g.drawImage(source, 0, 0, width, height, java.awt.Color.WHITE, null);
		}
		finally {
			g.dispose();
		}
		return target;
	}

	private static byte[] toJpeg(BufferedImage image) throws IOException {
		ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		try (MemoryCacheImageOutputStream stream = new MemoryCacheImageOutputStream(out)) {
			writer.setOutput(stream);
			ImageWriteParam param = writer.getDefaultWriteParam();
			param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
			param.setCompressionQuality(JPEG_QUALITY);
			writer.write(null, new IIOImage(image, null, null), param);
		}
		finally {
			writer.dispose();
		}
		return out.toByteArray();
	}
}
