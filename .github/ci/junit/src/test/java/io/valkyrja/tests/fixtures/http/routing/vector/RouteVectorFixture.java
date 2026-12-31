/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.http.routing.vector;

import io.valkyrja.container.manager.Container;
import io.valkyrja.http.message.enum_.RequestMethod;
import io.valkyrja.http.message.response.Response;
import io.valkyrja.http.middleware.contract.ResponseSentMiddlewareContract;
import io.valkyrja.http.middleware.contract.RouteDispatchedMiddlewareContract;
import io.valkyrja.http.middleware.contract.RouteMatchedMiddlewareContract;
import io.valkyrja.http.middleware.contract.SendingResponseMiddlewareContract;
import io.valkyrja.http.middleware.contract.ThrowableCaughtMiddlewareContract;
import io.valkyrja.http.routing.collection.RouteCollection;
import io.valkyrja.http.routing.constant.Regex;
import io.valkyrja.http.routing.data.DynamicRoute;
import io.valkyrja.http.routing.data.Parameter;
import io.valkyrja.http.routing.data.Route;
import io.valkyrja.http.routing.data.contract.DynamicRouteContract;
import io.valkyrja.http.routing.data.contract.ParameterContract;
import io.valkyrja.http.routing.data.contract.RouteContract;
import io.valkyrja.http.routing.factory.RouteFactory;
import io.valkyrja.http.routing.processor.Processor;
import io.valkyrja.http.struct.request.contract.RequestStructContract;
import io.valkyrja.http.struct.response.contract.ResponseStructContract;
import io.valkyrja.tests.fixtures.http.middleware.vector.MiddlewareVectorFixture;
import io.valkyrja.tests.fixtures.http.struct.QueryStructFixture;
import io.valkyrja.tests.fixtures.http.struct.ResponseStructFixture;
import io.valkyrja.tests.fixtures.type.IntTypeFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import io.valkyrja.type.contract.TypeContract;
import io.valkyrja.type.data.Cast;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/** Builds the routes that an http routing vector describes, and projects routing results back. */
public final class RouteVectorFixture {

    /** The Regex constant names that the vectors use, in the order a pattern maps back to one. */
    private static final List<String> REGEX_NAMES =
            List.of(
                    "ANY",
                    "NUM",
                    "SLUG",
                    "UUID",
                    "UUID_V4",
                    "ULID",
                    "VLID_V4",
                    "ALPHA",
                    "ALPHA_LOWERCASE",
                    "ALPHA_UPPERCASE",
                    "ALPHA_NUM",
                    "ALPHA_NUM_UNDERSCORE");

    private RouteVectorFixture() {}

    /** Narrow a vector value to a map. */
    @SuppressWarnings("unchecked")
    public static Map<String, @Nullable Object> map(@Nullable Object value) {
        if (!(value instanceof Map<?, ?>)) {
            throw new VectorConsumerErrorFixture("The vector value is not a map");
        }

        return (Map<String, @Nullable Object>) value;
    }

    /** Narrow a vector value to a list of maps. */
    public static List<Map<String, @Nullable Object>> maps(@Nullable Object value) {
        if (!(value instanceof List<?> list)) {
            throw new VectorConsumerErrorFixture("The vector value is not a list");
        }

        List<Map<String, @Nullable Object>> maps = new ArrayList<>();

        for (Object item : list) {
            maps.add(map(item));
        }

        return maps;
    }

    /** Narrow a vector value to a string. */
    public static String string(@Nullable Object value) {
        if (!(value instanceof String string)) {
            throw new VectorConsumerErrorFixture("The vector value is not a string");
        }

        return string;
    }

    /**
     * Build a route from a neutral spec. A spec with parameters and a regex takes the dynamic route
     * constructor. A spec with one of the two takes the route that the factory makes from the path,
     * then the given key. Each other key is applied with the method that the key names.
     */
    public static RouteContract route(Map<String, @Nullable Object> spec) {
        String path = string(spec.get("path"));
        String name = string(spec.get("name"));
        boolean hasParameters = spec.containsKey("parameters");
        boolean hasRegex = spec.containsKey("regex");
        RouteContract route;

        if (hasParameters && hasRegex) {
            route =
                    new DynamicRoute(
                            path,
                            name,
                            string(spec.get("regex")),
                            parameters(maps(spec.get("parameters"))),
                            (container, matched) -> new Response());
        } else if (hasParameters || hasRegex) {
            RouteContract made =
                    RouteFactory.fromRoute(
                            new Route(path, name, (container, matched) -> new Response()));

            if (!(made instanceof DynamicRouteContract dynamic)) {
                throw new VectorConsumerErrorFixture(
                        "The factory makes a static route for the path "
                                + path
                                + ", which has no method for the parameters or the regex");
            }

            if (hasParameters) {
                dynamic = dynamic.withParameters(parameterArray(maps(spec.get("parameters"))));
            }

            if (hasRegex) {
                dynamic = dynamic.withRegex(string(spec.get("regex")));
            }

            route = dynamic;
        } else {
            route = new Route(path, name, (container, matched) -> new Response());
        }

        if (spec.containsKey("methods")) {
            route = route.withRequestMethods(methods(spec.get("methods")));
        }

        if (spec.containsKey("routeMatchedMiddleware")) {
            route =
                    route.withRouteMatchedMiddleware(
                            MiddlewareVectorFixture.array(
                                    spec.get("routeMatchedMiddleware"),
                                    RouteMatchedMiddlewareContract.class));
        }

        if (spec.containsKey("routeDispatchedMiddleware")) {
            route =
                    route.withRouteDispatchedMiddleware(
                            MiddlewareVectorFixture.array(
                                    spec.get("routeDispatchedMiddleware"),
                                    RouteDispatchedMiddlewareContract.class));
        }

        if (spec.containsKey("throwableCaughtMiddleware")) {
            route =
                    route.withThrowableCaughtMiddleware(
                            MiddlewareVectorFixture.array(
                                    spec.get("throwableCaughtMiddleware"),
                                    ThrowableCaughtMiddlewareContract.class));
        }

        if (spec.containsKey("sendingResponseMiddleware")) {
            route =
                    route.withSendingResponseMiddleware(
                            MiddlewareVectorFixture.array(
                                    spec.get("sendingResponseMiddleware"),
                                    SendingResponseMiddlewareContract.class));
        }

        if (spec.containsKey("responseSentMiddleware")) {
            route =
                    route.withResponseSentMiddleware(
                            MiddlewareVectorFixture.array(
                                    spec.get("responseSentMiddleware"),
                                    ResponseSentMiddlewareContract.class));
        }

        if (spec.containsKey("requestStruct")) {
            route = route.withRequestStruct(requestStruct(string(spec.get("requestStruct"))));
        }

        if (spec.containsKey("responseStruct")) {
            route = route.withResponseStruct(responseStruct(string(spec.get("responseStruct"))));
        }

        return route;
    }

    /** Build a dynamic route from a neutral spec. */
    public static DynamicRouteContract dynamicRoute(Map<String, @Nullable Object> spec) {
        if (!(route(spec) instanceof DynamicRouteContract dynamic)) {
            throw new VectorConsumerErrorFixture("The vector route is not a dynamic route");
        }

        return dynamic;
    }

    /** Build a collection, processing each route the way the service provider does first. */
    public static RouteCollection collection(List<Map<String, @Nullable Object>> specs) {
        var collection = new RouteCollection();
        var processor = new Processor();

        for (Map<String, @Nullable Object> spec : specs) {
            collection.add(processor.route(route(spec)));
        }

        return collection;
    }

    /** Get a container, holding the type of each cast type name when the cast types are bound. */
    public static Container container(boolean castTypesBound) {
        var container = new Container();

        if (castTypesBound) {
            container.bind(IntTypeFixture.class, IntTypeFixture::make);
        }

        return container;
    }

    /** Build parameters from neutral parameter specs. */
    public static ParameterContract[] parameterArray(List<Map<String, @Nullable Object>> specs) {
        return parameters(specs).toArray(new ParameterContract[0]);
    }

    /** Build parameters from neutral parameter specs. */
    public static List<ParameterContract> parameters(List<Map<String, @Nullable Object>> specs) {
        List<ParameterContract> parameters = new ArrayList<>();

        for (Map<String, @Nullable Object> spec : specs) {
            parameters.add(parameter(spec));
        }

        return parameters;
    }

    /**
     * Build a parameter with the two-argument constructor, and apply each other key with the method
     * that the key names.
     */
    public static ParameterContract parameter(Map<String, @Nullable Object> spec) {
        ParameterContract parameter =
                new Parameter(string(spec.get("name")), regex(string(spec.get("regex"))));

        if (spec.containsKey("cast")) {
            parameter = parameter.withCast(cast(map(spec.get("cast"))));
        }

        if (spec.containsKey("isOptional")) {
            parameter = parameter.withIsOptional(bool(spec.get("isOptional")));
        }

        if (spec.containsKey("shouldCapture")) {
            parameter = parameter.withShouldCapture(bool(spec.get("shouldCapture")));
        }

        if (spec.containsKey("default")) {
            parameter = parameter.withDefault(spec.get("default"));
        }

        if (spec.containsKey("value")) {
            parameter = parameter.withValue(spec.get("value"));
        }

        return parameter;
    }

    /**
     * Construct a parameter with the constructor whose arguments are the keys of the spec, or with
     * the shortest constructor and a method for each other key.
     */
    public static ParameterContract constructParameter(Map<String, @Nullable Object> spec) {
        if (spec.keySet().equals(Set.of("name", "regex"))) {
            return new Parameter(string(spec.get("name")), regex(string(spec.get("regex"))));
        }

        if (spec.keySet()
                .equals(
                        Set.of(
                                "name",
                                "regex",
                                "cast",
                                "isOptional",
                                "shouldCapture",
                                "default",
                                "value"))) {
            return new Parameter(
                    string(spec.get("name")),
                    regex(string(spec.get("regex"))),
                    cast(map(spec.get("cast"))),
                    bool(spec.get("isOptional")),
                    bool(spec.get("shouldCapture")),
                    spec.get("default"),
                    spec.get("value"));
        }

        return parameter(spec);
    }

    /** Build a cast from a neutral cast spec, whose type is a cast type name. */
    public static Cast cast(Map<String, @Nullable Object> spec) {
        if (!spec.keySet().equals(Set.of("type"))) {
            throw new VectorConsumerErrorFixture(
                    "Cast has no constructor for the arguments "
                            + spec.keySet()
                            + ", and no method that sets convert or isArray");
        }

        String type = string(spec.get("type"));

        return switch (type) {
            case "int" -> new Cast(IntTypeFixture.class);
            default -> throw new VectorConsumerErrorFixture("Unknown vector cast type " + type);
        };
    }

    /** Narrow a vector value to a boolean. */
    public static boolean bool(@Nullable Object value) {
        if (!(value instanceof Boolean bool)) {
            throw new VectorConsumerErrorFixture("The vector value is not a boolean");
        }

        return bool;
    }

    /** Narrow a vector value to a map of url data. */
    public static Map<String, Object> data(@Nullable Object value) {
        Map<String, Object> data = new LinkedHashMap<>();

        for (Map.Entry<String, @Nullable Object> entry : map(value).entrySet()) {
            Object item = entry.getValue();

            if (item == null) {
                throw new VectorConsumerErrorFixture("The vector url data holds null");
            }

            data.put(entry.getKey(), item);
        }

        return data;
    }

    /** Get the cast type name of a cast. */
    public static String castTypeName(Cast cast) {
        if (cast.getType() == IntTypeFixture.class) {
            return "int";
        }

        throw new VectorConsumerErrorFixture("No cast type name for " + cast.getType());
    }

    /** Get the pattern of a Regex constant name. */
    public static String regex(String name) {
        return switch (name) {
            case "ANY" -> Regex.ANY;
            case "NUM" -> Regex.NUM;
            case "SLUG" -> Regex.SLUG;
            case "UUID" -> Regex.UUID;
            case "UUID_V4" -> Regex.UUID_V4;
            case "ULID" -> Regex.ULID;
            case "VLID_V4" -> Regex.VLID_V4;
            case "ALPHA" -> Regex.ALPHA;
            case "ALPHA_LOWERCASE" -> Regex.ALPHA_LOWERCASE;
            case "ALPHA_UPPERCASE" -> Regex.ALPHA_UPPERCASE;
            case "ALPHA_NUM" -> Regex.ALPHA_NUM;
            case "ALPHA_NUM_UNDERSCORE" -> Regex.ALPHA_NUM_UNDERSCORE;
            default -> throw new VectorConsumerErrorFixture("Unknown vector regex " + name);
        };
    }

    /** Get the first Regex constant name whose pattern is the given pattern. */
    public static String regexName(String regex) {
        for (String name : REGEX_NAMES) {
            if (regex(name).equals(regex)) {
                return name;
            }
        }

        throw new VectorConsumerErrorFixture("No Regex constant holds the pattern " + regex);
    }

    /** Get the request methods of neutral method names. */
    public static RequestMethod[] methods(@Nullable Object names) {
        if (!(names instanceof List<?> list)) {
            throw new VectorConsumerErrorFixture("The vector methods are not a list");
        }

        return list.stream()
                .map(name -> RequestMethod.from(string(name)))
                .toArray(RequestMethod[]::new);
    }

    /** Get the neutral method names of request methods. */
    public static List<String> methodNames(List<RequestMethod> methods) {
        return methods.stream().map(RequestMethod::getValue).toList();
    }

    /** Get the parameter names of a route, or none for a static route. */
    public static List<String> parameterNames(RouteContract route) {
        return route instanceof DynamicRouteContract dynamic
                ? dynamic.getParameters().stream().map(ParameterContract::getName).toList()
                : List.of();
    }

    /** Get the request struct of a neutral struct id. */
    public static RequestStructContract requestStruct(String id) {
        return switch (id) {
            case "QueryRequestStructFixture" -> new QueryStructFixture();
            default -> throw new VectorConsumerErrorFixture("No request struct fixture for " + id);
        };
    }

    /** Get the response struct of a neutral struct id. */
    public static ResponseStructContract responseStruct(String id) {
        return switch (id) {
            case "ResponseStructFixture" -> new ResponseStructFixture();
            default -> throw new VectorConsumerErrorFixture("No response struct fixture for " + id);
        };
    }

    /** Get the neutral id of a request struct. */
    public static String structId(RequestStructContract struct) {
        if (struct instanceof QueryStructFixture) {
            return "QueryRequestStructFixture";
        }

        return struct.getClass().getSimpleName();
    }

    /** Get the neutral id of a response struct. */
    public static String structId(ResponseStructContract struct) {
        return struct.getClass().getSimpleName();
    }

    /** Project a matched route to its name and the value of each parameter, or null. */
    public static @Nullable Map<String, @Nullable Object> projectMatch(
            @Nullable RouteContract route) {
        if (route == null) {
            return null;
        }

        Map<String, @Nullable Object> parameters = new LinkedHashMap<>();

        if (route instanceof DynamicRouteContract dynamic) {
            for (ParameterContract parameter : dynamic.getParameters()) {
                Object value = parameter.getValue();
                Map<String, @Nullable Object> type = new LinkedHashMap<>();

                if (value instanceof TypeContract typeValue) {
                    type.put("type", typeValue.asValue());
                }

                parameters.put(parameter.getName(), value instanceof TypeContract ? type : value);
            }
        }

        Map<String, @Nullable Object> projection = new LinkedHashMap<>();
        projection.put("name", route.getName());
        projection.put("parameters", parameters);

        return projection;
    }

    /**
     * Order a list that the vector compares as a set by the order of the expected list, so a
     * missing or extra item still fails.
     */
    public static List<String> inExpectedOrder(List<String> actual, @Nullable Object expected) {
        List<?> order = expected instanceof List<?> list ? list : List.of();
        List<String> sorted = new ArrayList<>(actual);

        sorted.sort(
                (left, right) -> Integer.compare(position(order, left), position(order, right)));

        return sorted;
    }

    private static int position(List<?> order, String item) {
        int index = order.indexOf(item);

        return index < 0 ? Integer.MAX_VALUE : index;
    }
}
