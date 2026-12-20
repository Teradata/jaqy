/*
 * Copyright (c) 2026 Teradata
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
package com.teradata.jaqy.utils;

import java.io.IOException;
import java.io.OutputStream;

/**
 * An output stream that can be canceled, in which case the data written is
 * not kept.
 *
 * @author  Heng Yuan
 */
public abstract class AbortableOutputStream extends OutputStream
{
    /**
     * Cancel the output.  It can also be called after close () has an error.
     *
     * @throws  IOException
     *          in case of error.
     */
    public abstract void abort () throws IOException;

    /**
     * Cancel an output.  If it cannot be canceled, then it is just closed.
     *
     * @param   os
     *          the output stream.  It can be null.
     * @throws  IOException
     *          in case of error.
     */
    public static void abort (OutputStream os) throws IOException
    {
        if (os instanceof AbortableOutputStream)
            ((AbortableOutputStream)os).abort ();
        else if (os != null)
            os.close ();
    }
}
