/*-
 * #%L
 * A Java library to facilitate building user-interfaces for
 * 		simple Fiji plugins.
 * %%
 * Copyright (C) 2026 Institut Pasteur
 * %%
 * Redistribution and use in source and binary forms, with or without modification,
 * are permitted provided that the following conditions are met:
 * 
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 * 
 * 3. Neither the name of the Institut Pasteur nor the names of its contributors
 *    may be used to endorse or promote products derived from this software without
 *    specific prior written permission.
 * 
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED.
 * IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT,
 * INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING,
 * BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE,
 * DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF
 * LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE
 * OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED
 * OF THE POSSIBILITY OF SUCH DAMAGE.
 * #L%
 */
package org.scijava.ui.config.fiji.listeners;

import java.util.function.Consumer;

import org.apposed.appose.BuildListener;
import org.apposed.appose.TaskEvent;
import org.scijava.ui.config.visitors.gui.Progress;

/**
 * Implementation of a BuildListener and a Consumer&lt;TaskEvent&gt; that writes
 * everything to a Config-UI Progress instance: task messages, build output,
 * build errors, and build progress titles.
 */
public class ProgressApposeListener implements BuildListener, Consumer< TaskEvent >
{

	private final Progress progress;

	public ProgressApposeListener( final Progress progress )
	{
		this.progress = progress;
	}

	@Override
	public void accept( final TaskEvent event )
	{
		if ( event.message != null && !event.message.isEmpty() )
			progress.message( event.responseType + " - " + event.message );
		if ( event.maximum > 0 )
			progress.set( ( double ) event.current / event.maximum );
	}

	protected void log( final String msg )
	{
		if ( msg != null && !msg.isEmpty() )
			progress.message( msg );
	}

	/**
	 * Build progress titles (e.g. "Solving") go to the panel as well; the
	 * fraction itself is too coarse to be useful in the panel.
	 */
	protected void log( final String msg, final double progress )
	{
		log( msg );
	}

	@Override
	public void buildStarted( final String envName )
	{
		log( "[" + envName + "] Build started" );
	}

	@Override
	public void buildProgress( final String envName, final String title, final long current, final long maximum )
	{
		log( "[" + envName + "] " + title, ( double ) current / maximum );
	}

	@Override
	public void buildError( final String envName, final String text )
	{
		/*
		 * NB: Pixi writes its regular chatter, including the success line, to
		 * stderr. Do not prefix it with ERROR: real build failures are reported
		 * through buildFinished and by the thrown BuildException.
		 */
		log( "[" + envName + "] " + text );
	}

	@Override
	public void buildFinished( final String envName, final Throwable error )
	{
		if ( error == null )
			log( "[" + envName + "] Build finished" );
		else
		{
			log( "[" + envName + "] Build finished with error: " + error.getMessage() );
			error.printStackTrace();
		}
	}

	@Override
	public void buildOutput( final String envName, final String text )
	{
		log( "[" + envName + "] " + text );
	}
}
