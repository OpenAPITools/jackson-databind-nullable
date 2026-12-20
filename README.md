# jackson-databind-nullable

[![Build Status](https://api.travis-ci.com/OpenAPITools/jackson-databind-nullable.svg?branch=master&status=passed)](https://app.travis-ci.com/github/OpenAPITools/jackson-databind-nullable)

This module provides a `JsonNullable` wrapper class and a Jackson module to serialize/deserialize it.
The `JsonNullable` wrapper shall be used to wrap Java bean fields for which it is important to distinguish between an explicit `"null"` and the field not being present.
A typical usage is when implementing [Json Merge Patch](https://tools.ietf.org/html/rfc7386) where an explicit `"null"` has the meaning "set this field to null / remove this field" whereas a non-present field has the meaning "don't change the value of this field".

The module comes with an integrated `ValueExtractor` that automatically unwraps the contained value of the `JsonNullable` if used together with javax.validation Bean validation (JSR 380). 

Note: a lot of people use `Optional` to bring this behavior.
Although it kinda works, it's not a good idea because:
* Beans shouldn't have `Optional` fields.
  `Optional` was designed to be used only as method return value.
* `Optional` should never be null.
  The goal of `Optional` is to wrap the `null` and prevent NPE so the code should be designed to never assign `null` to an `Optional`.
  A code invoking a method returning an Optional should be confident that this Optional is not null.
  
## Installation

The module is compatible with JDK8+
```
./mvnw clean install
```

## Usage

`JsonNullable` shall primarily be used in bean fields.

If we have the following class
```java
public static class Pet {
    
    @Size(max = 10)   
    public JsonNullable<String> name = JsonNullable.undefined();
    
    public Pet name(JsonNullable<String> name) {
        this.name = name;
        return this;
    }
}

```
And we instantiate the mapper either for JSON
```java
import com.fasterxml.jackson.databind.ObjectMapper;

// ...

ObjectMapper mapper = new ObjectMapper();
mapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);
mapper.registerModule(new JsonNullableModule());
```
or for XML
```java
import com.fasterxml.jackson.dataformat.xml.XmlMapper;

// ...

XmlMapper xmlMapper = new XmlMapper();
xmlMapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);
xmlMapper.registerModule(new JsonNullableModule());
```
`setSerializationInclusion` changes only what the mapper writes, never what `readValue` returns, and `JsonNullable` bean properties ignore it: `undefined()` is always omitted, and by default `of(null)` is written as `null` (the [`allowSuppressNulls` option](#suppressing-null-values) omits it too). It drops plain `null` properties from the output. Through that it also changes `convertValue`, which writes and then reads: a `null` value that `NON_NULL` drops on the write reads back as `undefined()` instead of `of(null)` ([#55](https://github.com/OpenAPITools/jackson-databind-nullable/issues/55)).

Then we can serialize
```java
assertEquals("{}", mapper.writeValueAsString(new Pet().name(JsonNullable.<String>undefined())));
assertEquals("{\"name\":null}", mapper.writeValueAsString(new Pet().name(JsonNullable.<String>of(null))));
assertEquals("{\"name\":\"Rex\"}", mapper.writeValueAsString(new Pet().name(JsonNullable.of("Rex"))));

```
and deserialize
```java
assertEquals(JsonNullable.of("Rex"), mapper.readValue("{\"name\":\"Rex\"}", Pet.class).name);
assertEquals(JsonNullable.<String>of(null), mapper.readValue("{\"name\":null}", Pet.class).name);
assertEquals(JsonNullable.<String>undefined(), mapper.readValue("{}", Pet.class).name);

```

### Blank strings

By default a blank string (`""` or whitespace only) sent for a non-String `JsonNullable`
deserializes to `JsonNullable.undefined()`, as if the property were absent. If your clients
send a blank string to mean "clear this value" (common with PATCH requests), enable
`mapBlankStringToNull` so it deserializes to `JsonNullable.of(null)` instead:
```java
mapper.registerModule(new JsonNullableModule().mapBlankStringToNull(true));
// Jackson 3: JsonMapper mapper = JsonMapper.builder().addModule(new JsonNullableJackson3Module().mapBlankStringToNull(true)).build();

// given a bean with a JsonNullable<Integer> age property:
assertEquals(JsonNullable.<Integer>of(null), mapper.readValue("{\"age\":\"\"}", Person.class).age);
```
`JsonNullable<String>` properties are never affected: a blank string is a valid string value.
A converter declared with `@JsonDeserialize(contentConverter = ...)` on a `JsonNullable<T>` property resolves to Jackson's own `StdDelegatingDeserializer` (Jackson 3: `StdConvertingDeserializer`) for the wrapped value, so a blank string still takes the shortcut above and the converter is not invoked for it; unchanged from earlier versions.
A `DelegatingDeserializer` an application registers around a type's deserializer (directly, or via a `BeanDeserializerModifier`) is classified by the innermost deserializer it ultimately wraps, not by its own class, so a pass-through wrapper around Jackson's own deserializer keeps the shortcut above and one around an application deserializer keeps deferring to it.
A deserializer that extends one of Jackson's own concrete deserializers (`EnumDeserializer`, `BeanDeserializer`, `NumberDeserializers.NumberDeserializer`, ...) keeps the shortcut above, since it inherits Jackson's own blank-string handling; one that implements deserialization on Jackson's abstract bases (`JsonDeserializer`, `StdDeserializer`, `StdScalarDeserializer`, ...) receives the token instead; and a wrapper that does not extend `DelegatingDeserializer` (or does not override `getDelegatee()`) is classified by its own class rather than by what it wraps, so a wrapper should extend `DelegatingDeserializer` to be seen through.

### Suppressing null values

By default `JsonNullable.of(null)` and `JsonNullable.ofNull()` serialize as an explicit JSON `null`,
even when the mapper's inclusion is set to `NON_NULL` or `NON_ABSENT`; only `undefined()` is omitted,
and only on bean properties.
If shared request/response models should leave a property out of the response body entirely, enable
`allowSuppressNulls` ([#51](https://github.com/OpenAPITools/jackson-databind-nullable/issues/51)):
```java
mapper.registerModule(new JsonNullableModule().allowSuppressNulls(true));
// Jackson 3: JsonMapper mapper = JsonMapper.builder().addModule(new JsonNullableJackson3Module().allowSuppressNulls(true)).build();

// given a bean with a JsonNullable<String> name property:
assertEquals("{}", mapper.writeValueAsString(new Pet().name(JsonNullable.<String>of(null))));
assertEquals("{\"name\":\"Rex\"}", mapper.writeValueAsString(new Pet().name(JsonNullable.of("Rex"))));
```
Suppression applies to bean properties only — the same places where `undefined()` was already omitted.
Root values, array and collection elements and `Map` values cannot skip entries mid-stream and still serialize as `null`.
A plain `null` reference of a `JsonNullable` property is suppressed too; non-`JsonNullable` properties are not affected.
Deserialization is unchanged.

An explicit `@JsonInclude(JsonInclude.Include.ALWAYS)` on a property takes precedence over `allowSuppressNulls`
and keeps that property in the output as a JSON `null` — a per-property escape hatch for mixed PATCH/response models.
Other per-property inclusion settings do not override the flag.
Omitting `value` in a property's `@JsonInclude` also selects `ALWAYS`: a content-only annotation such as `@JsonInclude(content = Include.NON_EMPTY)` keeps a JSON `null` under `allowSuppressNulls`, like an explicit `ALWAYS` does. Use `@JsonInclude(value = Include.USE_DEFAULTS, content = Include.NON_EMPTY)` to inherit the mapper's value inclusion and let `allowSuppressNulls` omit that null.

`JsonNullable` can also be used as a `@JsonCreator` constructor parameter.
An absent property is passed to the constructor as `JsonNullable.undefined()` rather than as `null`, so it stays distinguishable from an explicit `null`.

`JsonNullable` also works as a record component on Jackson 2 and Jackson 3, the same way as for fields.
A property missing from the JSON reaches the record as `JsonNullable.undefined()` and an explicit `null` as `JsonNullable.of(null)`.
When writing, `undefined()` is left out and, by default, `of(null)` is written as `null`; with `allowSuppressNulls`, it is omitted like on any other bean property.

On the class path, the `ValueExtractor` is registered automatically via the Java Service loader mechanism (see [Limitations](#limitations) for the module path). The example class above will validate as follows
```java
// instantiate javax.validation.Validator
Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
Pet myPet = new Pet().name(JsonNullable.of("My Pet's really long name"));
Set<ConstraintViolation<Pet>> validationResult = validator.validate(myPet);
assertEquals(1, validationResult.size());
```

## Requiring a property to be present

`@Present` checks that a `JsonNullable` was set: `JsonNullable.undefined()` and a `null` reference are invalid, an explicit `null` (`JsonNullable.of(null)`) and any value are valid.
It is the opposite of `@NotNull` on a `JsonNullable`, which accepts an undefined property and rejects an explicit `null`.
The `ValueExtractor` unwraps `JsonNullable` by default, so the constraint only sees the wrapper when unwrapping is skipped where it is used:
```java
import jakarta.validation.valueextraction.Unwrapping;
import org.openapitools.jackson.nullable.jakarta.Present;

@Present(payload = Unwrapping.Skip.class)
public JsonNullable<String> color = JsonNullable.undefined();
```
The annotation comes in two packages with the same name, `org.openapitools.jackson.nullable.jakarta` for `jakarta.validation` and `org.openapitools.jackson.nullable.javax` for `javax.validation`.
Without the payload, while the module's `ValueExtractor` is registered (the default on the class path), an undefined property and a `null` reference pass unchecked and a defined value, an explicit `null` included, makes Hibernate Validator throw an `UnexpectedTypeException` (HV000030); without the extractor a plain `@Present` simply checks presence. This was measured on Hibernate Validator 6.2.5, 7.0.5, 8.0.2, 9.0.1 and 9.1.4.
In a composed constraint that carries `@Present(payload = Unwrapping.Skip.class)` as a meta-annotation the payload is ignored and an undefined property passes; give the payload where the composed annotation is used.

## Limitations

* Doesn't work with `@JsonUnwrapped`.
* On the module path with Java 17 or newer, nothing is registered through the Java Service loader: `ObjectMapper.findModules()` / `findAndRegisterModules()` won't find `JsonNullableModule`, Jackson 3 won't discover `JsonNullableJackson3Module`, and the `ValueExtractor` isn't picked up either. The Java 17 module descriptor declares Jackson 2, Jackson 3 and both validation APIs as optional, and service declarations for optional dependencies would fail module resolution when they are absent (see [#100](https://github.com/OpenAPITools/jackson-databind-nullable/issues/100)). Register the module explicitly instead:
  ```java
  mapper.registerModule(new JsonNullableModule());                             // Jackson 2
  JsonMapper mapper = JsonMapper.builder().addModule(new JsonNullableJackson3Module()).build();  // Jackson 3

  Validator validator = Validation.byDefaultProvider().configure()
          .addValueExtractor(new JsonNullableJakartaValueExtractor())    // or JsonNullableValueExtractor for javax.validation
          .buildValidatorFactory().getValidator();
  ```
  On the class path all of these are registered automatically. On the module path with Java 9 to 16, `JsonNullableModule` is still discovered, but the `ValueExtractor` has to be registered with your validator explicitly on the module path regardless of Java version.
