/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.message.param.contract;

import java.util.List;
import java.util.Map;

public interface ParsedBodyParamCollectionContract extends ListParamCollectionContract {

    @Override
    ParsedBodyParamCollectionContract with(Map<String, List<String>> params);

    @Override
    ParsedBodyParamCollectionContract withAdded(Map<String, List<String>> params);
}
