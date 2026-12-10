package gebxby.gebxbyblog.service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Splits article text into plain words, mentions, and links for server-side processing. */
public final class ContentTextTokenizer {
    private static final Pattern WORD = Pattern.compile("\\S+");
    private static final Pattern MENTION = Pattern.compile("^@([A-Za-z0-9._]{3,24})(?=[.,!?;:)]*$).*");

    private ContentTextTokenizer() {}

    public enum Kind { TEXT, MENTION, LINK }

    public record Token(String value, Kind kind) {}

    public static List<Token> tokenize(String text) {
        List<Token> tokens = new ArrayList<>();
        if (text == null || text.isBlank()) return tokens;
        Matcher matcher = WORD.matcher(text);
        while (matcher.find()) {
            String word = matcher.group();
            Kind kind = word.matches("(?i)^https?://\\S+$") ? Kind.LINK
                    : MENTION.matcher(word).matches() ? Kind.MENTION : Kind.TEXT;
            tokens.add(new Token(word, kind));
        }
        return tokens;
    }
}
