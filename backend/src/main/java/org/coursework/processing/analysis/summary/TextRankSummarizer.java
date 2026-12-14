package org.coursework.processing.analysis.summary;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.coursework.processing.analysis.fields.ExtractedField;
import org.coursework.processing.analysis.fields.FieldType;

public class TextRankSummarizer implements Summarizer {
	private static final int MIN_LENGTH = 15;
	private static final int MAX_LENGTH = 500;
	private static final int MIN_WORDS = 3;
	private static final int MAX_CANDIDATES = 1500;
	private static final int RANK_ITERATIONS = 20;
	private static final double DAMPING = 0.85;
	private static final double DUPLICATE_SHARE = 0.75;

	private static final Set<String> STOP_WORDS = Set.of("этот", "этого", "этой", "этом", "быть", "если", "когда", "который", "которая", "которые", "также",
	    "более", "очень", "может", "можно", "нужно", "через", "между", "после", "перед", "того", "этих", "будет", "были", "было", "была", "есть", "для", "как",
	    "что", "или", "при", "все", "его", "они", "она", "оно", "где", "чем", "так", "это");
	private static final Pattern WORD_SEPARATOR = Pattern.compile("[^\\p{L}\\d]+");
	private static final Pattern CAPTION = Pattern.compile("^(?:Рисунок|Рис\\.|Таблица|Табл\\.|Листинг|Формат:)", Pattern.CASE_INSENSITIVE);
	private static final Pattern DEPENDS_ON_PREVIOUS = Pattern
	    .compile("^(?:Они|Он|Она|Оно|Это|Эти|Этот|Эта|Такие|Также|Однако|Поэтому|Тогда|Затем|Кроме|Данн\\p{L}+|Указанн\\p{L}+)\\b");
	private static final Pattern CODE = Pattern
	    .compile("[{}\\[\\]<>;=@#$\\\\_*^~`].*[{}\\[\\]<>;=@#$\\\\_*^~`]|\\b(?:function|var|return|public|private|class|import|void|px|http|https|www)\\b"
	        + "|\\w\\(\\)|\\b[a-z]+[A-Z]\\w*\\(|\\b\\w+\\.\\w+\\(|\\bassert\\w*\\(|://|\\.(?:css|js|html|java|xml)\\b", Pattern.CASE_INSENSITIVE);

	private record Candidate(String sentence, Set<String> words) {
	}

	@Override
	public String summarize(String text, List<ExtractedField> fields, int maxSentences) {
		if (text == null || text.isBlank() || maxSentences <= 0)
			return "";

		List<Candidate> candidates = pickCandidates(text);
		if (candidates.isEmpty())
			return fallback(text, fields);

		List<Set<String>> words = candidates.stream().map(Candidate::words).toList();
		double[] rank = textRank(words);
		double[] score = new double[candidates.size()];
		for (int i = 0; i < score.length; i++) {
			score[i] = 10 * rank[i] + bonus(candidates.get(i).sentence());
		}

		List<Integer> chosen = chooseByParts(words, score, Math.min(maxSentences, candidates.size()));
		if (chosen.isEmpty())
			return fallback(text, fields);
		return chosen.stream().sorted().map(i -> withEnding(candidates.get(i).sentence())).collect(Collectors.joining(" "));
	}

	private static List<Candidate> pickCandidates(String text) {
		boolean russian = cyrillicShare(text) >= 0.5;
		List<Candidate> result = new ArrayList<>();
		for (String sentence : SentenceSplitter.split(text)) {
			if (result.size() >= MAX_CANDIDATES)
				break;
			if (!isUsable(sentence, russian))
				continue;
			Set<String> words = significantWords(sentence);
			if (words.size() >= MIN_WORDS)
				result.add(new Candidate(sentence, words));
		}
		return result;
	}

	private static boolean isUsable(String s, boolean russianDocument) {
		if (s.length() < MIN_LENGTH || s.length() > MAX_LENGTH)
			return false;
		if (s.indexOf('|') >= 0 || s.charAt(0) == '(' || s.startsWith("№"))
			return false;
		if (CAPTION.matcher(s).find() || CODE.matcher(s).find())
			return false;
		if (russianDocument && cyrillicShare(s) < 0.5)
			return false;
		long visible = s.chars().filter(c -> !Character.isWhitespace(c)).count();
		long letters = s.chars().filter(Character::isLetter).count();
		long digits = s.chars().filter(Character::isDigit).count();
		return letters >= 0.55 * visible && digits <= 0.30 * visible;
	}

	private static double bonus(String sentence) {
		double bonus = 0;
		if (sentence.length() >= 40 && sentence.length() <= 250)
			bonus += 0.5;
		if (Character.isLowerCase(sentence.charAt(0)))
			bonus -= 1;
		if (DEPENDS_ON_PREVIOUS.matcher(sentence).find())
			bonus -= 4;
		return bonus;
	}

	private static List<Integer> chooseByParts(List<Set<String>> words, double[] score, int count) {
		List<Integer> chosen = new ArrayList<>();
		for (int part = 0; part < count; part++) {
			int from = part * words.size() / count;
			int to = (part + 1) * words.size() / count;
			int best = -1;
			for (int i = from; i < to; i++) {
				if (!duplicatesChosen(words, chosen, i) && (best < 0 || score[i] > score[best]))
					best = i;
			}
			if (best >= 0)
				chosen.add(best);
		}
		List<Integer> byScore = new ArrayList<>();
		for (int i = 0; i < score.length; i++)
			byScore.add(i);
		byScore.sort((a, b) -> Double.compare(score[b], score[a]));
		for (int i : byScore) {
			if (chosen.size() >= count)
				break;
			if (!chosen.contains(i) && !duplicatesChosen(words, chosen, i))
				chosen.add(i);
		}
		return chosen;
	}

	private static boolean duplicatesChosen(List<Set<String>> words, List<Integer> chosen, int candidate) {
		Set<String> candidateWords = words.get(candidate);
		for (int index : chosen) {
			Set<String> other = words.get(index);
			if (sharedWordCount(candidateWords, other) >= DUPLICATE_SHARE * Math.min(candidateWords.size(), other.size()))
				return true;
		}
		return false;
	}

	private static int sharedWordCount(Set<String> first, Set<String> second) {
		Set<String> smaller = first.size() <= second.size() ? first : second;
		Set<String> larger = smaller == first ? second : first;
		int count = 0;
		for (String word : smaller) {
			if (larger.contains(word))
				count++;
		}
		return count;
	}

	private static Set<String> significantWords(String sentence) {
		Set<String> result = new HashSet<>();
		for (String word : WORD_SEPARATOR.split(sentence.toLowerCase(Locale.ROOT))) {
			if (word.length() >= 4 && !STOP_WORDS.contains(word)) {
				result.add(word.length() > 5 ? word.substring(0, 5) : word);
			}
		}
		return result;
	}

	private static double[] textRank(List<Set<String>> words) {
		int n = words.size();
		double[][] weight = new double[n][n];
		double[] total = new double[n];
		double[] wordCountLog = words.stream().mapToDouble(tokens -> Math.log(tokens.size() + 1)).toArray();
		for (int i = 0; i < n; i++) {
			for (int j = i + 1; j < n; j++) {
				int common = sharedWordCount(words.get(i), words.get(j));
				if (common == 0)
					continue;
				double w = common / (wordCountLog[i] + wordCountLog[j]);
				weight[i][j] = w;
				weight[j][i] = w;
				total[i] += w;
				total[j] += w;
			}
		}
		for (int i = 0; i < n; i++) {
			for (int j = 0; j < n; j++) {
				if (weight[i][j] > 0)
					weight[i][j] /= total[j];
			}
		}

		double[] rank = new double[n];
		double[] next = new double[n];
		Arrays.fill(rank, 1.0 / n);
		for (int step = 0; step < RANK_ITERATIONS; step++) {
			for (int i = 0; i < n; i++) {
				double sum = 0;
				for (int j = 0; j < n; j++) {
					if (weight[i][j] > 0)
						sum += weight[i][j] * rank[j];
				}
				next[i] = (1 - DAMPING) / n + DAMPING * sum;
			}
			double[] previous = rank;
			rank = next;
			next = previous;
		}
		double max = Arrays.stream(rank).max().orElse(1);
		for (int i = 0; i < n; i++)
			rank[i] /= max;
		return rank;
	}

	private static String fallback(String text, List<ExtractedField> fields) {
		StringBuilder result = new StringBuilder();
		for (String line : text.split("\\R")) {
			String title = line.strip().replaceAll("\\s+", " ");
			if (title.length() >= 5 && title.length() <= 120 && title.chars().filter(Character::isLetter).count() >= 4) {
				result.append(withEnding(title));
				break;
			}
		}
		List<String> facts = new ArrayList<>();
		for (FieldType type : FieldType.values()) {
			List<String> values = fields.stream().filter(f -> f.type() == type).map(ExtractedField::value).distinct().limit(3).toList();
			if (!values.isEmpty()) {
				String label = switch (type) {
					case INN_UNVERIFIED -> "ИНН (контрольная цифра не совпадает)";
					case UNP -> "УНП";
					case UNP_UNVERIFIED -> "УНП (контрольная цифра не совпадает)";
					case KPP -> "КПП";
					default -> type.name();
				};
				facts.add(label + ": " + String.join(", ", values));
			}
		}
		if (!facts.isEmpty()) {
			if (result.length() > 0)
				result.append(' ');
			result.append("Найдено: ").append(String.join("; ", facts)).append('.');
		}
		return result.toString();
	}

	private static String withEnding(String sentence) {
		String trimmed = sentence.replaceAll("[:;,\\s]+$", "");
		char last = trimmed.charAt(trimmed.length() - 1);
		return ".!?".indexOf(last) >= 0 ? trimmed : trimmed + ".";
	}

	private static double cyrillicShare(String text) {
		long letters = text.chars().filter(Character::isLetter).count();
		long cyrillic = text.chars().filter(c -> c >= 0x0400 && c <= 0x04FF).count();
		return letters == 0 ? 0 : (double) cyrillic / letters;
	}
}
