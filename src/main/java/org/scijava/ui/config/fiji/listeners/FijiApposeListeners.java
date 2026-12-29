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

import ij.IJ;

public class FijiApposeListeners
{

	private static abstract class BasicBuildListener implements BuildListener, Consumer< TaskEvent >
	{

		protected abstract void log( String msg );

		protected abstract void error( String msg );

		protected abstract void progress( double d );

		protected void log( final String envName, final String text )
		{
			log( "[" + envName + "] " + text );
		}

		@Override
		public void buildError( final String envName, final String text )
		{
			log( envName, text );
		}

		@Override
		public void buildFinished( final String envName, final Throwable throwable )
		{
			if ( throwable == null )
				log( envName, "Build finished" );
			else
			{
				error( "[" + envName + "] Build finished with error: " + throwable.getMessage() );
				throwable.printStackTrace();
			}
		}

		@Override
		public void buildOutput( final String envName, final String text )
		{
			log( envName, text );
		}

		@Override
		public void buildProgress( final String envName, final String title, final long current, final long maximum )
		{
			log( envName, title );
			progress( ( double ) current / maximum );
		}

		@Override
		public void accept( final TaskEvent event )
		{
			if ( event.message != null && !event.message.isEmpty() )
				log( event.responseType + " - " + event.message );
			if ( event.maximum > 0 )
				progress( ( double ) event.current / event.maximum );
		}
	}

	private static final BasicBuildListener FIJI_STATUS_LISTENER = new BasicBuildListener()
	{

		@Override
		protected void log( final String msg )
		{
			IJ.showStatus( msg );
		}

		@Override
		protected void error( final String msg )
		{
			IJ.error( "Appose", msg );
		}

		@Override
		protected void progress( final double d )
		{
			IJ.showProgress( d );
		}
	};

	public static final BuildListener BUILD_LISTENER = FIJI_STATUS_LISTENER;

	public static final Consumer< TaskEvent > TASK_LISTENER = FIJI_STATUS_LISTENER;

}
