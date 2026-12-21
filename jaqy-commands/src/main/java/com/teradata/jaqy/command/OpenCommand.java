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
package com.teradata.jaqy.command;

import java.util.Arrays;
import java.util.Properties;
import java.util.regex.Pattern;

import org.apache.commons.cli.CommandLine;
import org.apache.commons.cli.Option;
import org.apache.commons.cli.OptionGroup;

import com.teradata.jaqy.CommandArgumentType;
import com.teradata.jaqy.JaqyInterpreter;
import com.teradata.jaqy.Session;
import com.teradata.jaqy.interfaces.Display;
import com.teradata.jaqy.utils.StringUtils;

/**
 * @author  Heng Yuan
 */
public class OpenCommand extends JaqyCommandAdapter
{
    public OpenCommand ()
    {
        super ("open");

        addOption ("u", "user", true, "specify the user");

        OptionGroup group = new OptionGroup ();
        Option option;
        option = new Option ("p", "password", true, "specify the password");
        group.addOption (option);
        option = new Option ("f", "prompt", false, "force password prompt");
        group.addOption (option);
        addOptionGroup (group);

        Option property = Option.builder ("D")
                                .argName ("name=value")
                                .numberOfArgs (2)
                                .valueSeparator ()
                                .desc ("set a connection property")
                                .build ();

        addOption (property);
    }

    @Override
    protected String getSyntax ()
    {
        return getCommand () + " [options] [url]";
    }

    @Override
    public String getDescription ()
    {
        return "opens a new JDBC session.";
    }

    @Override
    public CommandArgumentType getArgumentType ()
    {
        return CommandArgumentType.file;
    }

    private final static Pattern s_urlPassword = Pattern.compile ("(?i)((?:password|pwd)=)[^;&,]*");
    private final static Pattern s_urlUserInfo = Pattern.compile ("(//[^/:@]*:)[^/@]*@");

    private static boolean isSecretName (String name)
    {
        String lower = name.toLowerCase ();
        return lower.contains ("password") || lower.contains ("secret") ||
               lower.contains ("token") || "pwd".equals (lower);
    }

    /**
     * Hides the value of a -D property if its name looks like a secret.
     */
    private static String hideProperty (String property)
    {
        int index = property.indexOf ('=');
        if (index < 0 || !isSecretName (property.substring (0, index)))
            return property;
        return property.substring (0, index + 1) + StringUtils.HIDDEN_SECRET;
    }

    private static String hideUrl (String url)
    {
        String hidden = s_urlPassword.matcher (url).replaceAll ("$1" + StringUtils.HIDDEN_SECRET);
        return s_urlUserInfo.matcher (hidden).replaceAll ("$1" + StringUtils.HIDDEN_SECRET + "@");
    }

    @Override
    public String[] hideSecrets (String[] args)
    {
        String[] hidden = args.clone ();
        for (int i = 0; i < hidden.length; ++i)
        {
            String arg = hidden[i];
            if ("-p".equals (arg) || "--password".equals (arg))
            {
                if (i + 1 < hidden.length)
                    hidden[++i] = StringUtils.HIDDEN_SECRET;
            }
            else if (arg.startsWith ("--password="))
            {
                hidden[i] = "--password=" + StringUtils.HIDDEN_SECRET;
            }
            else if (arg.startsWith ("-p"))
            {
                hidden[i] = "-p" + StringUtils.HIDDEN_SECRET;
            }
            else if ("-D".equals (arg))
            {
                if (i + 1 < hidden.length)
                {
                    ++i;
                    if (hidden[i].indexOf ('=') >= 0)
                        hidden[i] = hideProperty (hidden[i]);
                    else if (isSecretName (hidden[i]) && i + 1 < hidden.length)
                        hidden[++i] = StringUtils.HIDDEN_SECRET;
                }
            }
            else if (arg.startsWith ("-D"))
            {
                hidden[i] = "-D" + hideProperty (arg.substring (2));
            }
            else if (!arg.startsWith ("-"))
            {
                hidden[i] = hideUrl (arg);
            }
        }
        return Arrays.equals (hidden, args) ? null : hidden;
    }

    @Override
    public void execute (String[] args, boolean silent, boolean interactive, JaqyInterpreter interpreter) throws Exception
    {
        Session session = interpreter.getSession ();
        Display display = interpreter.getDisplay ();

        if (session == null)
        {
            interpreter.error ("No active sessions.");
        }
        if (!session.isClosed ())
        {
            interpreter.error ("The current session already has a connection open.");
        }

        CommandLine cmdLine = getCommandLine (args);
        args = cmdLine.getArgs ();
        if (args.length == 0)
        {
            interpreter.error ("invalid command arguments.");
        }
        Properties prop = new Properties ();
        cmdLine.getOptions ();
        boolean hasUser = false;
        boolean hasPassword = false;
        for (Option option : cmdLine.getOptions ())
        {
            switch (option.getOpt ().charAt (0))
            {
                case 'u':
                {
                    prop.setProperty ("user", option.getValue ());
                    hasUser = true;
                    break;
                }
                case 'p':
                {
                    prop.setProperty ("password", option.getValue ());
                    hasPassword = true;
                    break;
                }
                case 'f':
                {
                    String password = display.getPassword (interpreter, "Password: ");
                    prop.setProperty ("password", password);
                    hasPassword = true;
                    break;
                }
                case 'D':
                {
                    String key = option.getValue (0);
                    String value = option.getValue (1);
                    prop.setProperty (key, value);
                    break;
                }
            }
        }

        if (hasUser && !hasPassword)
        {
            // use a blank password if the user is specified and password is not.
            prop.setProperty ("password", "");
        }
        session.open (args[0], prop, interpreter, display);
    }
}
