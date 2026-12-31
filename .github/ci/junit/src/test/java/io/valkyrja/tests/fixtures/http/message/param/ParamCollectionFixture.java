/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.http.message.param;

import io.valkyrja.http.message.param.abstract_.ParamCollection;
import java.util.Map;

/** A concrete param collection, to test the abstract base through. */
public final class ParamCollectionFixture extends ParamCollection {

    public ParamCollectionFixture(Map<String, Object> params) {
        super(params);
    }

    public static ParamCollectionFixture fromArray(Map<String, Object> data) {
        return (ParamCollectionFixture) fromArrayInternal(data, ParamCollectionFixture::new);
    }

    @Override
    protected ParamCollectionFixture copy() {
        return new ParamCollectionFixture(params);
    }
}
