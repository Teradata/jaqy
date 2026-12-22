/*
 * Copyright (c) 2017-2021 Teradata
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.teradata.jaqy.resultset;

import java.sql.NClob;
import java.sql.SQLException;

import com.teradata.jaqy.path.FilePath;

/**
 * @author  Heng Yuan
 */
public class CachedNClob extends CachedClob implements NClob
{
    public CachedNClob (NClob clob, int cacheSize, char[] charBuffer) throws SQLException
    {
        super (clob, cacheSize, charBuffer);
    }

    /**
     * Creates an object that was stored in a {@link RowStore}, which deletes
     * the file.
     */
    CachedNClob (long length, String cache, FilePath file)
    {
        super (length, cache, file);
    }
}
