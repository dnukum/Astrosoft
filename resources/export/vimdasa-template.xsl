<?xml version='1.0'?>
<xsl:stylesheet version="1.1" xmlns:xsl="http://www.w3.org/1999/XSL/Transform" 
xmlns:fo="http://www.w3.org/1999/XSL/Format"  exclude-result-prefixes="fo">	

	<xsl:template match="Vimshottari-Dasas">
	
		<xsl:apply-templates select="Major-Dasa" />
		
	</xsl:template>
	
	<xsl:template match="Major-Dasa">
	
		<fo:block span="all" font-weight="700" font-size="10pt" text-align="center" space-after="8pt" keep-with-next.within-column="always">
			<xsl:if test="position() &gt; 1">
				<xsl:attribute name="break-before">page</xsl:attribute>
			</xsl:if>
			<fo:block><xsl:value-of select="@Dasa" /></fo:block>
			<fo:block><xsl:value-of select="@Period" /></fo:block>
		</fo:block>
		
		<xsl:apply-templates select="Sub-Dasa[1]" />
		<xsl:apply-templates select="Sub-Dasa[2]" />
		<xsl:apply-templates select="Sub-Dasa[3]" />
		<xsl:apply-templates select="Sub-Dasa[4]">
			<xsl:with-param name="colBreak" select="'true'" />
		</xsl:apply-templates>
		<xsl:apply-templates select="Sub-Dasa[5]" />
		<xsl:apply-templates select="Sub-Dasa[6]" />
		<xsl:apply-templates select="Sub-Dasa[7]">
			<xsl:with-param name="colBreak" select="'true'" />
		</xsl:apply-templates>
		<xsl:apply-templates select="Sub-Dasa[8]" />
		<xsl:apply-templates select="Sub-Dasa[9]" />
				
	</xsl:template>
	
	<xsl:template match="Sub-Dasa">
		<xsl:param name="colBreak" select="'false'" />
	
		<fo:block keep-together.within-column="always" space-after="10pt">
			<xsl:if test="$colBreak = 'true'">
				<xsl:attribute name="break-before">column</xsl:attribute>
			</xsl:if>

		<!-- TABLE TITLE -->
		
		<fo:table width="145pt" margin-top="6pt" table-layout="fixed" keep-with-next.within-column="always">
			<fo:table-column column-width="145pt"/>
			<fo:table-body> <fo:table-row> <fo:table-cell padding-top="5pt" padding-after="5pt" >
			
				<fo:block text-align="center" font-size="8pt" font-weight="700">
					 <xsl:value-of select="@Dasa" />
				</fo:block>
				
			</fo:table-cell></fo:table-row></fo:table-body>
		</fo:table>
	
		<fo:table width="145pt" margin-top="2pt" table-layout="fixed" border-collapse="collapse" border-color="lightgray" border-left-style="solid" border-top-style="solid">
			<fo:table-column column-width="41pt"/>
			<fo:table-column column-width="52pt"/>
			<fo:table-column column-width="52pt"/>
		
			<!-- TABLE HEADER -->

			<fo:table-header> <fo:table-row >

				<xsl:for-each select="Anthara-Dasa[1]/child::node()" >

					<fo:table-cell padding-left="2pt" padding-top="4pt" border-color="lightgray" border-after-style="groove" border-right-style="solid">
			<fo:block font-size="8pt" font-family="sans-serif" font-weight="700">
				<xsl:value-of select="name()" />
			</fo:block>
		</fo:table-cell>

				</xsl:for-each>

			</fo:table-row></fo:table-header>
			
			<fo:table-body>	
	
				<xsl:for-each select="Anthara-Dasa" >
				
					<xsl:apply-templates select="." />	
					
				</xsl:for-each>
			
			</fo:table-body>
		</fo:table>
		</fo:block>
		
	</xsl:template>
	
	<xsl:template match="Anthara-Dasa" >

		<fo:table-row   >

			<xsl:for-each select="child::node()" >

				<fo:table-cell padding-left="2pt" padding-top="3pt" border-color="lightgray" border-right-style="solid" border-after-style="solid" >
					<fo:block  font-size="7.5pt" font-family="sans-serif">
						<xsl:value-of select="." />
					</fo:block>
				</fo:table-cell>

			</xsl:for-each>

		</fo:table-row>

	</xsl:template>

</xsl:stylesheet>
