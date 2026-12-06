package demo;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flipkart.zjsonpatch.JsonDiff;
import org.springframework.stereotype.Service;

/** Describes how one version of a document differs from the next, as a JSON Patch (RFC 6902). */
@Service
public class ChangeTracker {

    private final ObjectMapper mapper;

    public ChangeTracker(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public JsonNode diff(String before, String after) throws JsonProcessingException {
        JsonNode from = mapper.readTree(before);
        JsonNode to = mapper.readTree(after);
        return JsonDiff.asJson(from, to);
    }

    public int changeCount(String before, String after) throws JsonProcessingException {
        return diff(before, after).size();
    }
}
