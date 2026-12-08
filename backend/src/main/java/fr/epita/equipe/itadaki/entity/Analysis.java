package fr.epita.equipe.itadaki.entity;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;

/** Une estimation nutritionnelle d'un repas (par l'IA ou corrigée par l'utilisateur). */
@Entity
public class Analysis {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "meal_id")
	private Meal meal;

	@Column(nullable = false)
	private int attempt;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private AnalysisSource source;

	@Column(length = 500)
	private String feedback;

	@Column(nullable = false)
	private String dishName;

	@ElementCollection
	@CollectionTable(name = "analysis_ingredient", joinColumns = @JoinColumn(name = "analysis_id"))
	@OrderColumn(name = "position")
	private List<Ingredient> ingredients = new ArrayList<>();

	private double carbsG;
	private double fatG;
	private double proteinG;
	private int calories;

	private Double confidence;

	@Column(length = 1000)
	private String comment;

	@Column(nullable = false)
	private Instant createdAt;

	protected Analysis() {
	}

	public Analysis(AnalysisSource source, String feedback, String dishName, List<Ingredient> ingredients,
			NutritionTotals totals, Double confidence, String comment) {
		this.source = source;
		this.feedback = feedback;
		this.dishName = dishName;
		this.ingredients = new ArrayList<>(ingredients);
		this.carbsG = totals.carbsG();
		this.fatG = totals.fatG();
		this.proteinG = totals.proteinG();
		this.calories = totals.calories();
		this.confidence = confidence;
		this.comment = comment;
		this.createdAt = Instant.now().truncatedTo(ChronoUnit.MILLIS);
	}

	void attachTo(Meal meal, int attempt) {
		this.meal = meal;
		this.attempt = attempt;
	}

	public Long getId() {
		return id;
	}

	public Meal getMeal() {
		return meal;
	}

	public int getAttempt() {
		return attempt;
	}

	public AnalysisSource getSource() {
		return source;
	}

	public String getFeedback() {
		return feedback;
	}

	public String getDishName() {
		return dishName;
	}

	public List<Ingredient> getIngredients() {
		return ingredients;
	}

	public double getCarbsG() {
		return carbsG;
	}

	public double getFatG() {
		return fatG;
	}

	public double getProteinG() {
		return proteinG;
	}

	public int getCalories() {
		return calories;
	}

	public Double getConfidence() {
		return confidence;
	}

	public String getComment() {
		return comment;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
