<?xml version='1.0'?>
<xsl:stylesheet version="1.1" xmlns:xsl="http://www.w3.org/1999/XSL/Transform" 
xmlns:fo="http://www.w3.org/1999/XSL/Format"  exclude-result-prefixes="fo">	


<xsl:template match="Planetary-Position">
	
	<fo:table width="490pt" margin-top="40pt" table-layout="fixed" keep-with-next.within-page="always">
		<fo:table-column column-width="490pt"/>
		<fo:table-body> <fo:table-row> <fo:table-cell padding-top="5pt" padding-after="5pt" >
			<fo:block text-align="center" >
				 Planetary Position
			</fo:block>
		</fo:table-cell></fo:table-row></fo:table-body>
	</fo:table>

	<fo:table width="490pt" margin-top="10pt" table-layout="fixed" border-color="lightgray" border-left-style="solid" border-top-style="solid">
		<fo:table-column column-width="42pt"/>
		<fo:table-column column-width="50pt"/>
		<fo:table-column column-width="46pt"/>
		<fo:table-column column-width="67pt"/>
		<fo:table-column column-width="61pt"/>
		<fo:table-column column-width="46pt"/>
		<fo:table-column column-width="39pt"/>
		<fo:table-column column-width="54pt"/>
		<fo:table-column column-width="50pt"/>
		<fo:table-column column-width="35pt"/>

		<fo:table-header> <fo:table-row >

			<xsl:for-each select="Planet-Position[1]/*[self::Planet or self::Longitude or self::Rasi or self::NakshathraPada or self::JaiminiKaraka or self::Retrograde or self::Combust or self::Dignity or self::Functional-Status or self::Aspects]" >

				<fo:table-cell padding-left="2pt" padding-right="2pt" padding-top="4pt" padding-bottom="4pt" border-color="lightgray" border-after-style="groove" border-right-style="solid">
					<fo:block font-size="7.5pt" font-family="sans-serif" font-weight="700">
						<xsl:value-of select="name()" />
					</fo:block>
				</fo:table-cell>

			</xsl:for-each>

		</fo:table-row></fo:table-header>
		
		<fo:table-body >

			<xsl:for-each select="Planet-Position" >

				<fo:table-row >
					<xsl:for-each select="*[self::Planet or self::Longitude or self::Rasi or self::NakshathraPada or self::JaiminiKaraka or self::Retrograde or self::Combust or self::Dignity or self::Functional-Status or self::Aspects]" >
						<fo:table-cell padding-left="2pt" padding-right="2pt" padding-top="4pt" padding-bottom="4pt" border-color="lightgray" border-right-style="solid" border-after-style="solid" >
							<xsl:choose>
								<xsl:when test="self::Longitude and contains(., ' ')">
									<fo:block font-size="8.5pt" font-family="sans-serif">
										<xsl:value-of select="substring-before(., ' ')" />
									</fo:block>
									<fo:block font-size="8.5pt" font-family="sans-serif">
										<xsl:value-of select="substring-after(., ' ')" />
									</fo:block>
								</xsl:when>
								<xsl:otherwise>
									<fo:block font-size="8.5pt" font-family="sans-serif">
										<xsl:value-of select="." />
									</fo:block>
								</xsl:otherwise>
							</xsl:choose>
						</fo:table-cell>
					</xsl:for-each>
				</fo:table-row>

			</xsl:for-each>
		</fo:table-body>
	</fo:table>

</xsl:template>

</xsl:stylesheet>
