package fr.epita.equipe.itadaki.entity;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;

/** Un repas photographié et l'ensemble de ses analyses successives. */
@Entity
public class Meal {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** Nom du fichier dans le stockage des photos. */
	@Column(nullable = false)
	private String photoKey;

	@Column(nullable = false, length = 50)
	private String photoContentType;

	@Column(nullable = false)
	private Instant eatenAt;

	@Column(nullable = false)
	private Instant createdAt;

	@OneToMany(mappedBy = "meal", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("attempt ASC")
	private List<Analysis> analyses = new ArrayList<>();

	protected Meal() {
	}

	public Meal(String photoKey, String photoContentType, Instant eatenAt) {
		this.photoKey = photoKey;
		this.photoContentType = photoContentType;
		this.createdAt = Instant.now().truncatedTo(ChronoUnit.MILLIS);
		this.eatenAt = eatenAt != null ? eatenAt : this.createdAt;
	}

	/** Ajoute une analyse, qui devient l'analyse courante. */
	public void addAnalysis(Analysis analysis) {
		analysis.attachTo(this, analyses.size() + 1);
		analyses.add(analysis);
	}

	/** La dernière analyse : celle qui compte pour l'historique et les statistiques. */
	public Analysis currentAnalysis() {
		if (analyses.isEmpty()) {
			throw new IllegalStateException("Le repas " + id + " n'a aucune analyse");
		}
		return analyses.getLast();
	}

	public Long getId() {
		return id;
	}

	public String getPhotoKey() {
		return photoKey;
	}

	public String getPhotoContentType() {
		return photoContentType;
	}

	public Instant getEatenAt() {
		return eatenAt;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public List<Analysis> getAnalyses() {
		return Collections.unmodifiableList(analyses);
	}
}
