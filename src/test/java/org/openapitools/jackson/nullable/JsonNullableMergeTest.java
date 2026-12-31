package org.openapitools.jackson.nullable;

import com.fasterxml.jackson.annotation.JsonMerge;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JsonNullableMergeTest extends ModuleTestBase {

    static class Item {
        @JsonMerge
        public JsonNullable<Map<String, Integer>> counts = JsonNullable.undefined();
    }

    static class ExistingItem extends Item {
        ExistingItem() {
            counts = JsonNullable.of(new LinkedHashMap<>(Map.of("keep", 7, "one", 99)));
        }
    }

    @ParameterizedTest
    @MethodSource("jsonProcessors")
    void mergeIntoUndefinedMapCreatesPresentMap(JsonProcessor jsonProcessor) throws Exception {
        jsonProcessor.mapperWithModule();
        Item item = jsonProcessor.readValue(aposToQuotes("{'counts':{'one':1}}"), Item.class);

        assertEquals(JsonNullable.of(Map.of("one", 1)), item.counts);
    }

    @ParameterizedTest
    @MethodSource("jsonProcessors")
    void mergeIntoExistingMapPreservesAndUpdatesEntries(JsonProcessor jsonProcessor) throws Exception {
        jsonProcessor.mapperWithModule();
        ExistingItem item = jsonProcessor.readValue(
                aposToQuotes("{'counts':{'one':1,'two':2}}"), ExistingItem.class);

        assertEquals(Map.of("keep", 7, "one", 1, "two", 2), item.counts.get());
    }

    @ParameterizedTest
    @MethodSource("jsonProcessors")
    void mergeDistinguishesMissingFromExplicitNull(JsonProcessor jsonProcessor) throws Exception {
        jsonProcessor.mapperWithModule();
        Item omitted = jsonProcessor.readValue("{}", Item.class);
        Item explicitNull = jsonProcessor.readValue(aposToQuotes("{'counts':null}"), Item.class);

        assertEquals(JsonNullable.undefined(), omitted.counts);
        assertEquals(JsonNullable.of(null), explicitNull.counts);
    }

    @Test
    void jackson2UpdateWithEmptyObjectCreatesPresentEmptyMap() throws Exception {
        Item item = new Item();
        mapperWithJackson2Module().readerForUpdating(item).readValue(aposToQuotes("{'counts':{}}"));

        assertEquals(JsonNullable.of(Map.of()), item.counts);
    }

    @Test
    void jackson3UpdateWithEmptyObjectCreatesPresentEmptyMap() throws Exception {
        Item item = new Item();
        mapperWithJackson3Module().readerForUpdating(item).readValue(aposToQuotes("{'counts':{}}"));

        assertEquals(JsonNullable.of(Map.of()), item.counts);
    }
}
