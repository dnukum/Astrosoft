<?xml version='1.0'?>
<xsl:stylesheet version="1.1" xmlns:xsl="http://www.w3.org/1999/XSL/Transform" 
xmlns:fo="http://www.w3.org/1999/XSL/Format"  xmlns:av="Ashtavarga" exclude-result-prefixes="fo">	

	<xsl:template match="Ashtavargas">
		<fo:block font-weight="700" font-size="12pt" text-align="center" space-after="10pt" keep-with-next.within-page="always">
			Ashtavarga
		</fo:block>
		<fo:table width="490pt" table-layout="fixed">
			<fo:table-column column-width="122pt"/>
			<fo:table-column column-width="122pt"/>
			<fo:table-column column-width="122pt"/>
			<fo:table-column column-width="124pt"/>
			<fo:table-body>
				<xsl:for-each select="Ashtavarga">
					<fo:table-row keep-together.within-page="always">
						<fo:table-cell padding-bottom="14pt">
							<xsl:apply-templates select="av:Chart[1]" />
						</fo:table-cell>
						<fo:table-cell padding-bottom="14pt">
							<xsl:apply-templates select="av:Chart[@Name='Trikona']" />
						</fo:table-cell>
						<fo:table-cell padding-bottom="14pt">
							<xsl:apply-templates select="av:Chart[@Name='Ekathipathya']" />
						</fo:table-cell>
						<fo:table-cell padding-bottom="14pt" padding-left="6pt">
							<xsl:choose>
								<xsl:when test="Gunaharas">
									<xsl:apply-templates select="Gunaharas" />
								</xsl:when>
								<xsl:otherwise>
									<fo:block />
								</xsl:otherwise>
							</xsl:choose>
						</fo:table-cell>
					</fo:table-row>
				</xsl:for-each>
			</fo:table-body>
		</fo:table>
	</xsl:template>

	<xsl:template match="Gunaharas" >

		<fo:table width="118pt" space-before="8pt" space-after="8pt" table-layout="fixed">
			<fo:table-column column-width="78pt"/>
			<fo:table-column column-width="40pt"/>
			<fo:table-body>
		
			<xsl:for-each select="Gunahara" >

				<fo:table-row>

					<fo:table-cell>

						<fo:block font-size="8.5pt" font-family="sans-serif">
							<xsl:value-of select="@Name" />
						</fo:block>

					</fo:table-cell>

					<fo:table-cell>

						<fo:block font-size="8.5pt" font-family="sans-serif">
							<xsl:value-of select="." />
						</fo:block>

					</fo:table-cell>

				</fo:table-row>
			</xsl:for-each>

		 </fo:table-body> </fo:table>

	</xsl:template>

	<xsl:template match="av:Chart" >

		<fo:table width="116pt" border-separation="1pt" table-layout="fixed">
			<fo:table-column column-width="29pt"/>
			<fo:table-column column-width="29pt"/>
			<fo:table-column column-width="29pt"/>
			<fo:table-column column-width="29pt"/>

			<fo:table-body >

				<fo:table-row> 
					<xsl:apply-templates select="av:House[@No = 12]" />
					<xsl:apply-templates select="av:House[@No = 1]" />
					<xsl:apply-templates select="av:House[@No = 2]" />
					<xsl:apply-templates select="av:House[@No = 3]" />
				</fo:table-row>

				<fo:table-row> 
					<xsl:apply-templates select="av:House[@No = 11]" />

					<fo:table-cell number-columns-spanned="2" number-rows-spanned="2" > 
						<fo:block padding-top="14pt" text-align="center" font-size="6.5pt" font-family="sans-serif" font-weight="700"> 
							<xsl:value-of select="@Name" /> 
						</fo:block> 
					</fo:table-cell>
					
					<xsl:apply-templates select="av:House[@No = 4]" />
				</fo:table-row>

				<fo:table-row> 
					<xsl:apply-templates select="av:House[@No = 10]" />
					
					<xsl:apply-templates select="av:House[@No = 5]" />
				</fo:table-row>

				<fo:table-row> 
					<xsl:apply-templates select="av:House[@No = 9]" />
					<xsl:apply-templates select="av:House[@No = 8]" />
					<xsl:apply-templates select="av:House[@No = 7]" />
					<xsl:apply-templates select="av:House[@No = 6]" />
				</fo:table-row>

		    </fo:table-body>
	    </fo:table>

	</xsl:template>

	<xsl:template match="av:House" >

		<fo:table-cell border-width="0.3pt" border-style="solid" width="29pt" padding-top="5pt" padding-bottom="5pt" >
			<fo:block text-align="center" font-size="10pt" font-family="sans-serif" >
				<xsl:value-of select="." />
			</fo:block>
		</fo:table-cell>

	</xsl:template>

</xsl:stylesheet>