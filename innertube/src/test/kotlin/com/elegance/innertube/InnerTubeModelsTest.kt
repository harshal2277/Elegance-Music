package com.elegance.innertube

import com.elegance.innertube.models.AlbumItem
import com.elegance.innertube.models.ArtistItem
import com.elegance.innertube.models.Menu
import com.elegance.innertube.models.MusicTwoRowItemRenderer
import com.elegance.innertube.models.PlaylistItem
import com.elegance.innertube.models.SongItem
import com.elegance.innertube.models.WatchEndpoint
import com.elegance.innertube.models.response.AccountMenuResponse
import com.elegance.innertube.models.response.BrowseResponse
import com.elegance.innertube.models.response.CreatePlaylistResponse
import com.elegance.innertube.models.response.GetSearchSuggestionsResponse
import com.elegance.innertube.models.response.GetTranscriptResponse
import com.elegance.innertube.models.response.NextResponse
import com.elegance.innertube.models.response.PlayerResponse
import com.elegance.innertube.models.response.SearchResponse
import com.elegance.innertube.pages.ArtistPage
import com.elegance.innertube.pages.ItemParsers
import com.elegance.innertube.pages.PageHelper
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InnerTubeModelsTest {
    private val strictIgnoreUnknownJson = Json { ignoreUnknownKeys = true }
    private val clientJson = InnerTube.defaultJson

    @Test
    fun twoColumnPlaylistBrowseResponse_withMixedHeaderButtons_deserializesAndExtractsMetadata() {
        val rawJson =
            """
            {
              "responseContext": {"visitorData": "Cgt12345"},
              "contents": {
                "twoColumnBrowseResultsRenderer": {
                  "tabs": [
                    {
                      "tabRenderer": {
                        "content": {
                          "sectionListRenderer": {
                            "contents": [
                              {
                                "musicResponsiveHeaderRenderer": {
                                  "thumbnail": {
                                    "musicThumbnailRenderer": {
                                      "thumbnail": {
                                        "thumbnails": [
                                          {"url": "https://lh3.googleusercontent.com/cover=w226", "width": 226, "height": 226},
                                          {"url": "https://lh3.googleusercontent.com/cover=w544", "width": 544, "height": 544}
                                        ]
                                      }
                                    }
                                  },
                                  "buttons": [
                                    {
                                      "musicPlayButtonRenderer": {
                                        "playNavigationEndpoint": {
                                          "watchPlaylistEndpoint": {
                                            "playlistId": "PL12345",
                                            "params": "wAEB"
                                          }
                                        }
                                      }
                                    },
                                    {
                                      "toggleButtonRenderer": {
                                        "isToggled": false,
                                        "isDisabled": false,
                                        "defaultIcon": {"iconType": "BOOKMARK_BORDER"},
                                        "toggledIcon": {"iconType": "BOOKMARK"},
                                        "defaultServiceEndpoint": {
                                          "feedbackEndpoint": {"feedbackToken": "add_tok"}
                                        },
                                        "toggledServiceEndpoint": {
                                          "feedbackEndpoint": {"feedbackToken": "rem_tok"}
                                        }
                                      }
                                    },
                                    {
                                      "menuRenderer": {
                                        "items": [
                                          {
                                            "menuNavigationItemRenderer": {
                                              "text": {"runs": [{"text": "Shuffle play"}]},
                                              "icon": {"iconType": "MUSIC_SHUFFLE"},
                                              "navigationEndpoint": {
                                                "watchPlaylistEndpoint": {
                                                  "playlistId": "PL12345",
                                                  "params": "shuffle_params"
                                                }
                                              }
                                            }
                                          },
                                          {
                                            "menuNavigationItemRenderer": {
                                              "text": {"runs": [{"text": "Start radio"}]},
                                              "icon": {"iconType": "MIX"},
                                              "navigationEndpoint": {
                                                "watchPlaylistEndpoint": {
                                                  "playlistId": "RDAMPLPL12345"
                                                }
                                              }
                                            }
                                          }
                                        ],
                                        "topLevelButtons": [
                                          {
                                            "likeButtonRenderer": {
                                              "target": {"playlistId": "PL12345"},
                                              "likeStatus": "INDIFFERENT"
                                            }
                                          }
                                        ]
                                      }
                                    },
                                    {
                                      "subscribeButtonRenderer": {"subscribed": false}
                                    }
                                  ],
                                  "title": {"runs": [{"text": "Late Night &amp; Minimal"}]},
                                  "straplineTextOne": {
                                    "runs": [
                                      {
                                        "text": "Elegance Curated",
                                        "navigationEndpoint": {
                                          "browseEndpoint": {"browseId": "UCartist1"}
                                        }
                                      }
                                    ]
                                  },
                                  "subtitle": {"runs": [{"text": "Playlist"}, {"text": " • "}, {"text": "2026"}]},
                                  "secondSubtitle": {"runs": [{"text": "24 songs"}, {"text": " • "}, {"text": "1 hr 12 min"}]}
                                }
                              }
                            ]
                          }
                        }
                      }
                    }
                  ],
                  "secondaryContents": {
                    "sectionListRenderer": {
                      "contents": [
                        {
                          "musicPlaylistShelfRenderer": {
                            "playlistId": "PL12345",
                            "contents": [
                              {
                                "musicResponsiveListItemRenderer": {
                                  "thumbnail": {
                                    "musicThumbnailRenderer": {
                                      "thumbnail": {
                                        "thumbnails": [{"url": "https://img.youtube.com/vi/vid1/hqdefault.jpg"}]
                                      }
                                    }
                                  },
                                  "badges": [
                                    {"musicInlineBadgeRenderer": {"icon": {"iconType": "MUSIC_EXPLICIT_BADGE"}}}
                                  ],
                                  "flexColumns": [
                                    {
                                      "musicResponsiveListItemFlexColumnRenderer": {
                                        "text": {"runs": [{"text": "Track One"}]}
                                      }
                                    },
                                    {
                                      "musicResponsiveListItemFlexColumnRenderer": {
                                        "text": {
                                          "runs": [
                                            {
                                              "text": "Artist A",
                                              "navigationEndpoint": {
                                                "browseEndpoint": {
                                                  "browseId": "UCa1",
                                                  "browseEndpointContextSupportedConfigs": {
                                                    "browseEndpointContextMusicConfig": {
                                                      "pageType": "MUSIC_PAGE_TYPE_ARTIST"
                                                    }
                                                  }
                                                }
                                              }
                                            }
                                          ]
                                        }
                                      }
                                    }
                                  ],
                                  "fixedColumns": [
                                    {
                                      "musicResponsiveListItemFixedColumnRenderer": {
                                        "text": {"runs": [{"text": "3:45"}]}
                                      }
                                    }
                                  ],
                                  "playlistItemData": {
                                    "videoId": "vid1",
                                    "playlistSetVideoId": "set1"
                                  },
                                  "overlay": {
                                    "musicItemThumbnailOverlayRenderer": {
                                      "content": {
                                        "musicPlayButtonRenderer": {
                                          "playNavigationEndpoint": {
                                            "watchEndpoint": {
                                              "videoId": "vid1",
                                              "playlistId": "PL12345",
                                              "watchEndpointMusicSupportedConfigs": {
                                                "watchEndpointMusicConfig": {}
                                              }
                                            }
                                          }
                                        }
                                      }
                                    }
                                  },
                                  "menu": {
                                    "menuRenderer": {
                                      "items": [
                                        {
                                          "toggleMenuServiceItemRenderer": {
                                            "defaultIcon": {"iconType": "BOOKMARK_BORDER"},
                                            "defaultServiceEndpoint": {
                                              "feedbackEndpoint": {"feedbackToken": "lib_add"}
                                            },
                                            "toggledServiceEndpoint": {
                                              "feedbackEndpoint": {"feedbackToken": "lib_rem"}
                                            }
                                          }
                                        },
                                        {
                                          "menuNavigationItemRenderer": {}
                                        }
                                      ],
                                      "topLevelButtons": [
                                        {"buttonRenderer": {}}
                                      ]
                                    }
                                  }
                                }
                              },
                              {
                                "continuationItemRenderer": {
                                  "continuationEndpoint": {
                                    "continuationCommand": {"token": "next_songs_token"}
                                  }
                                }
                              }
                            ]
                          }
                        }
                      ],
                      "continuations": [
                        {"nextContinuationData": {"continuation": "section_cont_token"}}
                      ]
                    }
                  }
                }
              }
            }
            """.trimIndent()

        for (json in listOf(clientJson, strictIgnoreUnknownJson)) {
            val response = json.decodeFromString<BrowseResponse>(rawJson)
            val page = YouTube.parsePlaylistResponse("VLPL12345", response)

            assertEquals("PL12345", page.playlist.id)
            assertEquals("Late Night & Minimal", page.playlist.title)
            assertEquals("Elegance Curated", page.playlist.author?.name)
            assertEquals("UCartist1", page.playlist.author?.id)
            assertEquals("24 songs", page.playlist.songCountText)
            assertEquals("https://lh3.googleusercontent.com/cover=w544", page.playlist.thumbnail)
            assertEquals("PL12345", page.playlist.playEndpoint?.playlistId)
            assertEquals("shuffle_params", page.playlist.shuffleEndpoint?.params)
            assertEquals("RDAMPLPL12345", page.playlist.radioEndpoint?.playlistId)
            assertEquals("next_songs_token", page.songsContinuation)
            assertEquals("section_cont_token", page.continuation)
            assertEquals(1, page.songs.size)

            val song = page.songs.single()
            assertEquals("vid1", song.id)
            assertEquals("Track One", song.title)
            assertEquals("Artist A", song.artists.single().name)
            assertEquals(225, song.duration)
            assertTrue(song.explicit)
            assertEquals("lib_add", song.libraryAddToken)
            assertEquals("lib_rem", song.libraryRemoveToken)
            assertNull(song.musicVideoType)
        }
    }

    @Test
    fun twoColumnAlbumBrowseResponse_withMixedHeaderButtonsAndFallbackTrackFields_parsesCleanly() {
        val rawJson =
            """
            {
              "contents": {
                "twoColumnBrowseResultsRenderer": {
                  "tabs": [
                    {
                      "tabRenderer": {
                        "content": {
                          "sectionListRenderer": {
                            "contents": [
                              {
                                "musicResponsiveHeaderRenderer": {
                                  "thumbnail": {
                                    "croppedSquareThumbnailRenderer": {
                                      "thumbnail": {
                                        "thumbnails": [{"url": "https://lh3.googleusercontent.com/album=w544"}]
                                      }
                                    }
                                  },
                                  "title": {"runs": [{"text": "Monochrome LP"}]},
                                  "subtitle": {"runs": [{"text": "Album"}, {"text": " • "}, {"text": "2024"}]},
                                  "straplineTextOne": {
                                    "runs": [
                                      {
                                        "text": "Sabin Rai",
                                        "navigationEndpoint": {"browseEndpoint": {"browseId": "UCart"}}
                                      }
                                    ]
                                  },
                                  "subtitleBadges": [
                                    {"musicInlineBadgeRenderer": {"icon": {"iconType": "MUSIC_EXPLICIT_BADGE"}}}
                                  ],
                                  "buttons": [
                                    {
                                      "musicPlayButtonRenderer": {
                                        "playNavigationEndpoint": {
                                          "watchPlaylistEndpoint": {"playlistId": "OLAK5uy_album123"}
                                        }
                                      }
                                    },
                                    {
                                      "toggleButtonRenderer": {
                                        "defaultIcon": {"iconType": "LIBRARY_ADD"}
                                      }
                                    },
                                    {
                                      "menuRenderer": {
                                        "items": []
                                      }
                                    }
                                  ]
                                }
                              }
                            ]
                          }
                        }
                      }
                    }
                  ],
                  "secondaryContents": {
                    "sectionListRenderer": {
                      "contents": [
                        {
                          "musicShelfRenderer": {
                            "contents": [
                              {
                                "musicResponsiveListItemRenderer": {
                                  "flexColumns": [
                                    {
                                      "musicResponsiveListItemFlexColumnRenderer": {
                                        "text": {"runs": [{"text": "Opening Track"}]}
                                      }
                                    }
                                  ],
                                  "playlistItemData": {"videoId": "album_vid_1"},
                                  "overlay": {"musicItemThumbnailOverlayRenderer": {}}
                                }
                              },
                              {
                                "musicResponsiveListItemRenderer": {
                                  "flexColumns": [{}]
                                }
                              }
                            ]
                          }
                        }
                      ]
                    }
                  }
                }
              }
            }
            """.trimIndent()

        val response = strictIgnoreUnknownJson.decodeFromString<BrowseResponse>(rawJson)
        val page = YouTube.parseAlbumResponse("MPREb_test", response)

        assertEquals("MPREb_test", page.album.browseId)
        assertEquals("OLAK5uy_album123", page.album.playlistId)
        assertEquals("Monochrome LP", page.album.title)
        assertEquals(2024, page.album.year)
        assertEquals("https://lh3.googleusercontent.com/album=w544", page.album.thumbnail)
        assertTrue(page.album.explicit)
        assertEquals(listOf("Sabin Rai"), page.album.artists?.map { it.name })

        assertEquals(1, page.songs.size)
        val track = page.songs.single()
        assertEquals("album_vid_1", track.id)
        assertEquals("Opening Track", track.title)
        assertEquals("https://lh3.googleusercontent.com/album=w544", track.thumbnail)
        assertEquals(listOf("Sabin Rai"), track.artists.map { it.name })
    }

    @Test
    fun browseHomeAndArtistAndEditablePlaylist_tolerateMissingOptionalFieldsAndPolymorphicItems() {
        val homeJson =
            """
            {
              "contents": {
                "singleColumnBrowseResultsRenderer": {
                  "tabs": [
                    null,
                    {"expandableTabRenderer": {}},
                    {
                      "tabRenderer": {
                        "content": {
                          "sectionListRenderer": {
                            "header": {
                              "chipCloudRenderer": {
                                "chips": [
                                  {"chipCloudChipRenderer": {"text": {"runs": [{"text": "Focus"}]}}},
                                  {"unknownChipRenderer": {}}
                                ]
                              }
                            },
                            "contents": [
                              {
                                "musicCarouselShelfRenderer": {
                                  "header": {
                                    "musicCarouselShelfBasicHeaderRenderer": {
                                      "title": {"runs": [{"text": "Quick picks"}]},
                                      "moreContentButton": {"musicPlayButtonRenderer": {}}
                                    }
                                  },
                                  "contents": [
                                    {
                                      "musicTwoRowItemRenderer": {
                                        "title": {"runs": [{"text": "Broken Card Without Nav"}]},
                                        "thumbnailRenderer": {
                                          "musicThumbnailRenderer": {
                                            "thumbnail": {"thumbnails": [{"url": "https://example.com/a.jpg"}]}
                                          }
                                        }
                                      }
                                    },
                                    {
                                      "musicTwoRowItemRenderer": {
                                        "title": {"runs": [{"text": "Valid Album"}]},
                                        "thumbnailRenderer": {
                                          "musicThumbnailRenderer": {
                                            "thumbnail": {"thumbnails": [{"url": "https://example.com/album.jpg"}]}
                                          }
                                        },
                                        "navigationEndpoint": {
                                          "browseEndpoint": {
                                            "browseId": "MPREb_ok",
                                            "browseEndpointContextSupportedConfigs": {
                                              "browseEndpointContextMusicConfig": {
                                                "pageType": "MUSIC_PAGE_TYPE_ALBUM"
                                              }
                                            }
                                          }
                                        }
                                      }
                                    }
                                  ]
                                }
                              },
                              {
                                "musicCarouselShelfRenderer": {
                                  "header": {}
                                }
                              }
                            ],
                            "continuations": [
                              {"reloadContinuationData": {"continuation": "ignored"}},
                              {"nextContinuationData": {}}
                            ]
                          }
                        }
                      }
                    }
                  ]
                }
              }
            }
            """.trimIndent()

        val homePage = YouTube.parseHomeResponse(strictIgnoreUnknownJson.decodeFromString<BrowseResponse>(homeJson))
        assertEquals(1, homePage.chips?.size)
        assertEquals("Focus", homePage.chips?.single()?.title)
        assertNull(homePage.chips?.single()?.endpoint)
        assertEquals(1, homePage.sections.size)
        assertEquals("Quick picks", homePage.sections.single().title)
        assertEquals(1, homePage.sections.single().items.size)
        assertTrue(homePage.sections.single().items.single() is AlbumItem)
        assertNull(homePage.continuation)

        val artistJson =
            """
            {
              "header": {
                "musicImmersiveHeaderRenderer": {
                  "playButton": {"musicPlayButtonRenderer": {"playNavigationEndpoint": {"watchPlaylistEndpoint": {"playlistId": "RD_SHUFFLE"}}}},
                  "startRadioButton": {}
                }
              },
              "contents": {
                "singleColumnBrowseResultsRenderer": {
                  "tabs": [
                    {
                      "tabRenderer": {
                        "content": {
                          "sectionListRenderer": {
                            "contents": [
                              {
                                "musicShelfRenderer": {
                                  "contents": [
                                    {
                                      "musicResponsiveListItemRenderer": {
                                        "thumbnail": {
                                          "musicThumbnailRenderer": {
                                            "thumbnail": {"thumbnails": [{"url": "https://example.com/s.jpg"}]}
                                          }
                                        },
                                        "flexColumns": [
                                          {"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "Artist Song"}]}}}
                                        ],
                                        "playlistItemData": {"videoId": "art_v1"}
                                      }
                                    }
                                  ]
                                }
                              }
                            ]
                          }
                        }
                      }
                    }
                  ]
                }
              }
            }
            """.trimIndent()

        val artistPage = YouTube.parseArtistResponse("UCartist", strictIgnoreUnknownJson.decodeFromString<BrowseResponse>(artistJson))
        assertEquals("Artist", artistPage.artist.title)
        assertEquals("RD_SHUFFLE", artistPage.artist.shuffleEndpoint?.playlistId)
        assertNull(artistPage.artist.radioEndpoint)
        assertEquals(1, artistPage.sections.size)

        val editablePlaylistJson =
            """
            {
              "contents": {
                "twoColumnBrowseResultsRenderer": {
                  "tabs": [
                    {
                      "tabRenderer": {
                        "content": {
                          "sectionListRenderer": {
                            "contents": [
                              {
                                "musicEditablePlaylistDetailHeaderRenderer": {
                                  "header": {
                                    "musicResponsiveHeaderRenderer": {
                                      "title": {"runs": [{"text": "My Editable Mix"}]},
                                      "buttons": [
                                        {"musicPlayButtonRenderer": {}},
                                        {"buttonRenderer": {"text": {"runs": [{"text": "Edit"}]}}}
                                      ]
                                    }
                                  }
                                }
                              }
                            ]
                          }
                        }
                      }
                    }
                  ]
                }
              }
            }
            """.trimIndent()

        val editablePage = YouTube.parsePlaylistResponse("VLPL_EDIT", strictIgnoreUnknownJson.decodeFromString<BrowseResponse>(editablePlaylistJson))
        assertTrue(editablePage.playlist.isEditable)
        assertEquals("My Editable Mix", editablePage.playlist.title)
        assertTrue(editablePage.songs.isEmpty())
    }

    @Test
    fun searchNextPlayerAccountAndTranscriptResponses_handleMissingFieldsGracefully() {
        val searchSummaryJson =
            """
            {
              "contents": {
                "tabbedSearchResultsRenderer": {
                  "tabs": [
                    {
                      "tabRenderer": {
                        "content": {
                          "sectionListRenderer": {
                            "contents": [
                              {
                                "musicCardShelfRenderer": {
                                  "header": {"musicCardShelfHeaderBasicRenderer": {}},
                                  "contents": [
                                    {
                                      "musicResponsiveListItemRenderer": {
                                        "thumbnail": {"musicThumbnailRenderer": {"thumbnail": {"thumbnails": [{"url": "https://example.com/t.jpg"}]}}},
                                        "flexColumns": [
                                          {"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "Found Song"}]}}}
                                        ],
                                        "playlistItemData": {"videoId": "search_v1"}
                                      }
                                    }
                                  ]
                                }
                              }
                            ]
                          }
                        }
                      }
                    }
                  ]
                }
              },
              "continuationContents": {
                "musicShelfContinuation": {
                  "contents": [
                    {"continuationItemRenderer": {}},
                    {
                      "musicResponsiveListItemRenderer": {
                        "thumbnail": {"musicThumbnailRenderer": {"thumbnail": {"thumbnails": [{"url": "https://example.com/t2.jpg"}]}}},
                        "flexColumns": [
                          {"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "Cont Song"}]}}}
                        ],
                        "playlistItemData": {"videoId": "search_v2"}
                      }
                    }
                  ]
                }
              }
            }
            """.trimIndent()

        val searchSummary = YouTube.parseSearchSummaryResponse(strictIgnoreUnknownJson.decodeFromString<SearchResponse>(searchSummaryJson))
        assertEquals(1, searchSummary.summaries.size)
        assertEquals("Top result", searchSummary.summaries.single().title)
        assertEquals(1, searchSummary.summaries.single().items.size)

        val searchCont = YouTube.parseSearchContinuationResponse(strictIgnoreUnknownJson.decodeFromString<SearchResponse>(searchSummaryJson))
        assertEquals(1, searchCont.items.size)
        assertEquals("search_v2", searchCont.items.single().id)

        val emptySearchCont = strictIgnoreUnknownJson.decodeFromString<SearchResponse>("""{"continuationContents": {}}""")
        assertTrue(YouTube.parseSearchContinuationResponse(emptySearchCont).items.isEmpty())

        val suggestionsJson =
            """
            {
              "contents": [
                {
                  "searchSuggestionsSectionRenderer": {
                    "contents": [
                      {"searchSuggestionRenderer": {}},
                      {"searchSuggestionRenderer": {"suggestion": {"runs": [{"text": "ambient piano"}]}}}
                    ]
                  }
                }
              ]
            }
            """.trimIndent()
        val suggestions = YouTube.parseSearchSuggestionsResponse(strictIgnoreUnknownJson.decodeFromString<GetSearchSuggestionsResponse>(suggestionsJson))
        assertEquals(listOf("ambient piano"), suggestions.queries)

        val nextContJson =
            """
            {
              "continuationContents": {
                "playlistPanelContinuation": {
                  "contents": [
                    {"playlistPanelVideoRenderer": {}},
                    {
                      "playlistPanelVideoRenderer": {
                        "videoId": "next_v1",
                        "title": {"runs": [{"text": "Queue Track"}]},
                        "thumbnail": {"thumbnails": [{"url": "https://example.com/q.jpg"}]},
                        "selected": true
                      }
                    }
                  ],
                  "continuations": [
                    {"nextRadioContinuationData": {"continuation": "radio_next_tok"}}
                  ]
                }
              }
            }
            """.trimIndent()
        val nextParsed = YouTube.parseNextResponse(
            WatchEndpoint(videoId = "next_v1"),
            strictIgnoreUnknownJson.decodeFromString<NextResponse>(nextContJson),
        )
        assertEquals(1, nextParsed.result.items.size)
        assertEquals(0, nextParsed.result.currentIndex)
        assertEquals("radio_next_tok", nextParsed.result.continuation)

        val playerResponse =
            strictIgnoreUnknownJson.decodeFromString<PlayerResponse>(
                """{"streamingData": {"adaptiveFormats": [{"url": "https://example.com/audio"}]}}""",
            )
        assertEquals("", playerResponse.playabilityStatus.status)
        assertEquals(1, playerResponse.streamingData?.adaptiveFormats?.size)
        assertEquals(0, playerResponse.streamingData?.adaptiveFormats?.single()?.bitrate)

        val accountResp =
            strictIgnoreUnknownJson.decodeFromString<AccountMenuResponse>(
                """
                {
                  "actions": [
                    {},
                    {
                      "openPopupAction": {
                        "popup": {
                          "multiPageMenuRenderer": {
                            "header": {
                              "activeAccountHeaderRenderer": {
                                "accountName": {"runs": [{"text": "User"}]}
                              }
                            }
                          }
                        }
                      }
                    }
                  ]
                }
                """.trimIndent(),
            )
        val account = YouTube.parseAccountInfoResponse(accountResp)
        assertNotNull(account)
        assertEquals("User", account?.name)
        assertNull(account?.thumbnailUrl)

        val transcriptResp =
            strictIgnoreUnknownJson.decodeFromString<GetTranscriptResponse>(
                """
                {
                  "actions": [
                    {
                      "updateEngagementPanelAction": {
                        "content": {
                          "transcriptRenderer": {
                            "body": {
                              "transcriptBodyRenderer": {
                                "cueGroups": [
                                  {"transcriptCueGroupRenderer": {"cues": []}},
                                  {"transcriptCueGroupRenderer": {"cues": [{"transcriptCueRenderer": {"startOffsetMs": 1500, "cue": {"simpleText": " ♪ Hello ♪ "}}}]}}
                                ]
                              }
                            }
                          }
                        }
                      }
                    }
                  ]
                }
                """.trimIndent(),
            )
        assertEquals("[00:01.500]Hello", YouTube.parseTranscriptResponse(transcriptResp))

        val createPlaylist = strictIgnoreUnknownJson.decodeFromString<CreatePlaylistResponse>("""{}""")
        assertEquals("", createPlaylist.playlistId)
    }

    @Test
    fun clientJson_coercesExplicitNullsAndEmptyHelpersSafely() {
        val browseWithNulls =
            """
            {
              "contents": {
                "twoColumnBrowseResultsRenderer": {
                  "tabs": [
                    {
                      "tabRenderer": {
                        "content": {
                          "sectionListRenderer": {
                            "contents": [
                              {
                                "musicResponsiveHeaderRenderer": {
                                  "title": {"runs": [{"text": null}]},
                                  "thumbnail": {"musicThumbnailRenderer": {"thumbnail": null}},
                                  "buttons": [
                                    {"menuRenderer": null},
                                    {"musicPlayButtonRenderer": {"playNavigationEndpoint": null}}
                                  ]
                                }
                              }
                            ]
                          }
                        }
                      }
                    }
                  ]
                }
              }
            }
            """.trimIndent()

        val browse = clientJson.decodeFromString<BrowseResponse>(browseWithNulls)
        val playlistPage = YouTube.parsePlaylistResponse("PL_NULLS", browse)
        assertEquals("PL_NULLS", playlistPage.playlist.id)
        assertEquals("Playlist", playlistPage.playlist.title)
        assertNull(playlistPage.playlist.thumbnail)

        val playerWithNulls =
            clientJson.decodeFromString<PlayerResponse>(
                """{"playabilityStatus": null, "streamingData": {"adaptiveFormats": null}}""",
            )
        assertEquals("", playerWithNulls.playabilityStatus.status)
        assertTrue(playerWithNulls.streamingData?.adaptiveFormats?.isEmpty() == true)

        val emptyMenuTokens = PageHelper.extractLibraryTokensFromMenuItems(
            listOf(Menu.MenuRenderer.Item(toggleMenuServiceItemRenderer = Menu.MenuRenderer.Item.ToggleMenuServiceRenderer())),
        )
        assertNull(emptyMenuTokens.addToken)
        assertNull(emptyMenuTokens.removeToken)

        assertNull(ItemParsers.fromTwoRow(MusicTwoRowItemRenderer()))
    }

    @Test
    fun chartsBrowseResponse_withCarouselAndShelfSections_parsesCleanly() {
        val chartsJson =
            """
            {
              "header": {
                "musicHeaderRenderer": {
                  "title": {"runs": [{"text": "Charts"}]}
                }
              },
              "contents": {
                "singleColumnBrowseResultsRenderer": {
                  "tabs": [
                    {
                      "tabRenderer": {
                        "content": {
                          "sectionListRenderer": {
                            "header": {
                              "musicSideAlignedItemRenderer": {
                                "startItems": []
                              }
                            },
                            "contents": [
                              {
                                "musicShelfRenderer": {
                                  "title": {"runs": [{"text": "Top songs"}]},
                                  "subheaders": [{"musicSideAlignedItemRenderer": {}}],
                                  "bottomEndpoint": {
                                    "browseEndpoint": {"browseId": "VLPL4fGSI1pDJn6puJdseH2Rt9sMvt9E2M4i"}
                                  },
                                  "contents": [
                                    {
                                      "musicResponsiveListItemRenderer": {
                                        "thumbnail": {
                                          "musicThumbnailRenderer": {
                                            "thumbnail": {
                                              "thumbnails": [{"url": "https://lh3.googleusercontent.com/song1=w120-h120-l90-rj"}]
                                            }
                                          }
                                        },
                                        "badges": [
                                          {"musicInlineBadgeRenderer": {"icon": {"iconType": "MUSIC_EXPLICIT_BADGE"}}}
                                        ],
                                        "customIndexColumn": {
                                          "musicCustomIndexColumnRenderer": {
                                            "text": {"runs": [{"text": "1"}]},
                                            "icon": {"iconType": "ARROW_DROP_UP"}
                                          }
                                        },
                                        "flexColumns": [
                                          {
                                            "musicResponsiveListItemFlexColumnRenderer": {
                                              "text": {
                                                "runs": [
                                                  {
                                                    "text": "Chart Song One",
                                                    "navigationEndpoint": {
                                                      "watchEndpoint": {
                                                        "videoId": "chart_s1",
                                                        "watchEndpointMusicSupportedConfigs": {
                                                          "watchEndpointMusicConfig": {"musicVideoType": "MUSIC_VIDEO_TYPE_ATV"}
                                                        }
                                                      }
                                                    }
                                                  }
                                                ]
                                              }
                                            }
                                          },
                                          {
                                            "musicResponsiveListItemFlexColumnRenderer": {
                                              "text": {
                                                "runs": [
                                                  {
                                                    "text": "Artist Alpha",
                                                    "navigationEndpoint": {
                                                      "browseEndpoint": {
                                                        "browseId": "UC_alpha",
                                                        "browseEndpointContextSupportedConfigs": {
                                                          "browseEndpointContextMusicConfig": {"pageType": "MUSIC_PAGE_TYPE_ARTIST"}
                                                        }
                                                      }
                                                    }
                                                  },
                                                  {"text": " • "},
                                                  {"text": "120M plays"}
                                                ]
                                              }
                                            }
                                          }
                                        ],
                                        "fixedColumns": [
                                          {
                                            "musicResponsiveListItemFixedColumnRenderer": {
                                              "text": {"runs": [{"text": "3:20"}]}
                                            }
                                          }
                                        ],
                                        "playlistItemData": {"videoId": "chart_s1"},
                                        "overlay": {
                                          "musicItemThumbnailOverlayRenderer": {
                                            "content": {
                                              "musicPlayButtonRenderer": {
                                                "playNavigationEndpoint": {
                                                  "watchEndpoint": {
                                                    "videoId": "chart_s1",
                                                    "playlistId": "PL4fGSI1pDJn6puJdseH2Rt9sMvt9E2M4i",
                                                    "watchEndpointMusicSupportedConfigs": {
                                                      "watchEndpointMusicConfig": {"musicVideoType": "MUSIC_VIDEO_TYPE_ATV"}
                                                    }
                                                  }
                                                }
                                              }
                                            }
                                          }
                                        }
                                      }
                                    },
                                    {
                                      "musicResponsiveListItemRenderer": {
                                        "thumbnail": {
                                          "musicThumbnailRenderer": {
                                            "thumbnail": {"thumbnails": [{"url": "https://lh3.googleusercontent.com/song2=w120-h120"}]}
                                          }
                                        },
                                        "flexColumns": [
                                          {"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "Chart Song Two"}]}}},
                                          {"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "Artist Beta"}, {"text": " • "}, {"text": "85M plays"}]}}}
                                        ],
                                        "overlay": {
                                          "musicItemThumbnailOverlayRenderer": {
                                            "content": {
                                              "musicPlayButtonRenderer": {
                                                "playNavigationEndpoint": {
                                                  "watchEndpoint": {"videoId": "chart_s2"}
                                                }
                                              }
                                            }
                                          }
                                        }
                                      }
                                    }
                                  ]
                                }
                              },
                              {
                                "musicCarouselShelfRenderer": {
                                  "header": {
                                    "musicCarouselShelfBasicHeaderRenderer": {
                                      "title": {"runs": [{"text": "Top music videos"}]},
                                      "moreContentButton": {
                                        "buttonRenderer": {
                                          "navigationEndpoint": {
                                            "browseEndpoint": {"browseId": "VLPL_videos"}
                                          }
                                        }
                                      }
                                    }
                                  },
                                  "contents": [
                                    {
                                      "musicTwoRowItemRenderer": {
                                        "thumbnailRenderer": {
                                          "musicThumbnailRenderer": {
                                            "thumbnail": {"thumbnails": [{"url": "https://i.ytimg.com/vi/vid_chart/hqdefault.jpg"}]}
                                          }
                                        },
                                        "title": {"runs": [{"text": "Chart Video Hit"}]},
                                        "subtitle": {
                                          "runs": [
                                            {
                                              "text": "Video Star",
                                              "navigationEndpoint": {
                                                "browseEndpoint": {
                                                  "browseId": "UC_vstar",
                                                  "browseEndpointContextSupportedConfigs": {
                                                    "browseEndpointContextMusicConfig": {"pageType": "MUSIC_PAGE_TYPE_ARTIST"}
                                                  }
                                                }
                                              }
                                            },
                                            {"text": " • "},
                                            {"text": "45M views"}
                                          ]
                                        },
                                        "navigationEndpoint": {
                                          "watchEndpoint": {
                                            "videoId": "vid_chart",
                                            "watchEndpointMusicSupportedConfigs": {
                                              "watchEndpointMusicConfig": {"musicVideoType": "MUSIC_VIDEO_TYPE_OMV"}
                                            }
                                          }
                                        }
                                      }
                                    },
                                    {
                                      "musicTwoRowItemRenderer": {
                                        "thumbnailRenderer": {
                                          "musicThumbnailRenderer": {
                                            "thumbnail": {"thumbnails": [{"url": "https://lh3.googleusercontent.com/pl=w544"}]}
                                          }
                                        },
                                        "title": {"runs": [{"text": "Top 100 Global"}]},
                                        "subtitle": {"runs": [{"text": "YouTube Music"}]},
                                        "navigationEndpoint": {
                                          "browseEndpoint": {
                                            "browseId": "VLPL4fGSI1pDJn_global",
                                            "browseEndpointContextSupportedConfigs": {
                                              "browseEndpointContextMusicConfig": {"pageType": "MUSIC_PAGE_TYPE_PLAYLIST"}
                                            }
                                          }
                                        }
                                      }
                                    }
                                  ]
                                }
                              },
                              {
                                "musicShelfRenderer": {
                                  "title": {"runs": [{"text": "Top artists"}]},
                                  "contents": [
                                    {
                                      "musicResponsiveListItemRenderer": {
                                        "thumbnail": {
                                          "musicThumbnailRenderer": {
                                            "thumbnail": {"thumbnails": [{"url": "https://lh3.googleusercontent.com/art1=w120-h120"}]}
                                          }
                                        },
                                        "flexColumns": [
                                          {"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "Sabin Rai"}]}}},
                                          {"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "2.1M monthly listeners"}]}}}
                                        ],
                                        "navigationEndpoint": {
                                          "browseEndpoint": {
                                            "browseId": "UC_sabin",
                                            "browseEndpointContextSupportedConfigs": {
                                              "browseEndpointContextMusicConfig": {"pageType": "MUSIC_PAGE_TYPE_ARTIST"}
                                            }
                                          }
                                        },
                                        "menu": {
                                          "menuRenderer": {
                                            "items": [
                                              {
                                                "menuNavigationItemRenderer": {
                                                  "icon": {"iconType": "MUSIC_SHUFFLE"},
                                                  "navigationEndpoint": {"watchPlaylistEndpoint": {"playlistId": "RD_sabin_shuffle"}}
                                                }
                                              }
                                            ]
                                          }
                                        }
                                      }
                                    },
                                    {
                                      "musicResponsiveListItemRenderer": {
                                        "thumbnail": {
                                          "musicThumbnailRenderer": {
                                            "thumbnail": {"thumbnails": [{"url": "https://lh3.googleusercontent.com/art2=w120-h120"}]}
                                          }
                                        },
                                        "flexColumns": [
                                          {
                                            "musicResponsiveListItemFlexColumnRenderer": {
                                              "text": {
                                                "runs": [
                                                  {
                                                    "text": "Indie Channel",
                                                    "navigationEndpoint": {
                                                      "browseEndpoint": {
                                                        "browseId": "UC_indie",
                                                        "browseEndpointContextSupportedConfigs": {
                                                          "browseEndpointContextMusicConfig": {"pageType": "MUSIC_PAGE_TYPE_USER_CHANNEL"}
                                                        }
                                                      }
                                                    }
                                                  }
                                                ]
                                              }
                                            }
                                          }
                                        ]
                                      }
                                    }
                                  ]
                                }
                              },
                              {
                                "musicCarouselShelfRenderer": {
                                  "header": {
                                    "musicCarouselShelfBasicHeaderRenderer": {
                                      "title": {"runs": [{"text": "Trending &amp; Viral"}]}
                                    }
                                  },
                                  "contents": [
                                    {
                                      "musicResponsiveListItemRenderer": {
                                        "thumbnail": {
                                          "musicThumbnailRenderer": {
                                            "thumbnail": {"thumbnails": [{"url": "https://lh3.googleusercontent.com/trend=w120-h120"}]}
                                          }
                                        },
                                        "flexColumns": [
                                          {"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "Viral Track"}]}}},
                                          {"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "Rising Star"}]}}}
                                        ],
                                        "playlistItemData": {"videoId": "trend_v1"},
                                        "navigationEndpoint": {}
                                      }
                                    },
                                    {}
                                  ]
                                }
                              },
                              {
                                "musicCarouselShelfRenderer": {
                                  "header": {
                                    "musicCarouselShelfBasicHeaderRenderer": {
                                      "title": {"runs": [{"text": "Genres"}]}
                                    }
                                  },
                                  "contents": [
                                    {"musicNavigationButtonRenderer": {"buttonText": {"runs": [{"text": "Pop"}]}}}
                                  ]
                                }
                              },
                              {
                                "musicShelfRenderer": {}
                              },
                              {
                                "musicCarouselShelfRenderer": {
                                  "header": {"musicCarouselShelfBasicHeaderRenderer": {"title": {"runs": [{"text": "Null Contents"}]}}},
                                  "contents": null
                                }
                              }
                            ],
                            "continuations": [
                              {"nextContinuationData": {"continuation": "charts_next_tok"}}
                            ]
                          }
                        }
                      }
                    }
                  ]
                }
              }
            }
            """.trimIndent()

        for (json in listOf(clientJson, strictIgnoreUnknownJson)) {
            val response = json.decodeFromString<BrowseResponse>(chartsJson)
            val chartsPage = YouTube.parseChartsResponse(response)

            assertNull(chartsPage.chips)
            assertEquals("charts_next_tok", chartsPage.continuation)
            assertEquals(4, chartsPage.sections.size)

            val topSongs = chartsPage.sections[0]
            assertEquals("Top songs", topSongs.title)
            assertEquals("VLPL4fGSI1pDJn6puJdseH2Rt9sMvt9E2M4i", topSongs.endpoint?.browseId)
            assertEquals(2, topSongs.items.size)
            val song1 = topSongs.items[0] as SongItem
            assertEquals("chart_s1", song1.id)
            assertEquals("Chart Song One", song1.title)
            assertEquals(listOf("Artist Alpha"), song1.artists.map { it.name })
            assertEquals(200, song1.duration)
            assertTrue(song1.explicit)
            assertEquals("PL4fGSI1pDJn6puJdseH2Rt9sMvt9E2M4i", song1.endpoint?.playlistId)

            val song2 = topSongs.items[1] as SongItem
            assertEquals("chart_s2", song2.id)
            assertEquals(listOf("Artist Beta"), song2.artists.map { it.name })

            val topVideos = chartsPage.sections[1]
            assertEquals("Top music videos", topVideos.title)
            assertEquals("VLPL_videos", topVideos.endpoint?.browseId)
            assertEquals(2, topVideos.items.size)
            val videoHit = topVideos.items[0] as SongItem
            assertEquals("vid_chart", videoHit.id)
            assertEquals(listOf("Video Star"), videoHit.artists.map { it.name })
            assertEquals("MUSIC_VIDEO_TYPE_OMV", videoHit.musicVideoType)
            assertEquals("vid_chart", videoHit.endpoint?.videoId)
            val globalPlaylist = topVideos.items[1] as PlaylistItem
            assertEquals("PL4fGSI1pDJn_global", globalPlaylist.id)
            assertEquals("Top 100 Global", globalPlaylist.title)

            val topArtists = chartsPage.sections[2]
            assertEquals("Top artists", topArtists.title)
            assertEquals(2, topArtists.items.size)
            val artist1 = topArtists.items[0] as ArtistItem
            assertEquals("UC_sabin", artist1.id)
            assertEquals("Sabin Rai", artist1.title)
            assertEquals("RD_sabin_shuffle", artist1.shuffleEndpoint?.playlistId)
            val artist2 = topArtists.items[1] as ArtistItem
            assertEquals("UC_indie", artist2.id)
            assertEquals("Indie Channel", artist2.title)

            val trending = chartsPage.sections[3]
            assertEquals("Trending & Viral", trending.title)
            assertEquals(1, trending.items.size)
            val trendSong = trending.items.single() as SongItem
            assertEquals("trend_v1", trendSong.id)
            assertEquals(listOf("Rising Star"), trendSong.artists.map { it.name })

            // Verify parseHomeResponse remains preserved (carousel shelves only)
            val homeParsed = YouTube.parseHomeResponse(response)
            assertEquals(listOf("Top music videos", "Trending & Viral"), homeParsed.sections.map { it.title })
        }
    }

    @Test
    fun artistBrowseResponse_extractsProfileMetadataOrderedSectionsAndLatestRelease() {
        val artistJson =
            """
            {
              "header": {
                "musicImmersiveHeaderRenderer": {
                  "title": {"runs": [{"text": "Nights &amp; Echoes"}]},
                  "description": {"runs": [{"text": "Atmospheric indie project from Kathmandu."}]},
                  "thumbnail": {
                    "musicThumbnailRenderer": {
                      "thumbnail": {"thumbnails": [{"url": "https://lh3.googleusercontent.com/banner=w1080"}]}
                    }
                  },
                  "subscriptionButton": {
                    "subscribeButtonRenderer": {
                      "subscribed": false,
                      "longSubscriberCountText": {"runs": [{"text": "1.8M subscribers"}]},
                      "subscriberCountText": {"runs": [{"text": "1.8M"}]}
                    }
                  },
                  "monthlyListenerCount": {"runs": [{"text": "4.2M monthly audience"}]},
                  "playButton": {
                    "buttonRenderer": {
                      "navigationEndpoint": {"watchPlaylistEndpoint": {"playlistId": "RD_SHUF_ART"}}
                    }
                  },
                  "startRadioButton": {
                    "buttonRenderer": {
                      "navigationEndpoint": {"watchPlaylistEndpoint": {"playlistId": "RD_RAD_ART"}}
                    }
                  }
                }
              },
              "contents": {
                "singleColumnBrowseResultsRenderer": {
                  "tabs": [
                    {
                      "tabRenderer": {
                        "content": {
                          "sectionListRenderer": {
                            "contents": [
                              {
                                "musicCarouselShelfRenderer": {
                                  "header": {
                                    "musicCarouselShelfBasicHeaderRenderer": {
                                      "title": {"runs": [{"text": "Fans might also like"}]}
                                    }
                                  },
                                  "contents": [
                                    {
                                      "musicTwoRowItemRenderer": {
                                        "title": {"runs": [{"text": "Similar Act"}]},
                                        "thumbnailRenderer": {
                                          "musicThumbnailRenderer": {
                                            "thumbnail": {"thumbnails": [{"url": "https://lh3.googleusercontent.com/sim=w226"}]}
                                          }
                                        },
                                        "navigationEndpoint": {
                                          "browseEndpoint": {
                                            "browseId": "UC_SIM1",
                                            "browseEndpointContextSupportedConfigs": {
                                              "browseEndpointContextMusicConfig": {"pageType": "MUSIC_PAGE_TYPE_ARTIST"}
                                            }
                                          }
                                        }
                                      }
                                    }
                                  ]
                                }
                              },
                              {
                                "musicCarouselShelfRenderer": {
                                  "header": {
                                    "musicCarouselShelfBasicHeaderRenderer": {
                                      "title": {"runs": [{"text": "Albums"}]},
                                      "moreContentButton": {
                                        "buttonRenderer": {
                                          "navigationEndpoint": {
                                            "browseEndpoint": {"browseId": "MPADUC_NE", "params": "albums_p"}
                                          }
                                        }
                                      }
                                    }
                                  },
                                  "contents": [
                                    {
                                      "musicTwoRowItemRenderer": {
                                        "title": {"runs": [{"text": "Silver LP"}]},
                                        "subtitle": {"runs": [{"text": "Album"}, {"text": " • "}, {"text": "2024"}]},
                                        "thumbnailRenderer": {
                                          "musicThumbnailRenderer": {
                                            "thumbnail": {"thumbnails": [{"url": "https://lh3.googleusercontent.com/lp=w544"}]}
                                          }
                                        },
                                        "navigationEndpoint": {
                                          "browseEndpoint": {
                                            "browseId": "MPREb_lp2024",
                                            "browseEndpointContextSupportedConfigs": {
                                              "browseEndpointContextMusicConfig": {"pageType": "MUSIC_PAGE_TYPE_ALBUM"}
                                            }
                                          }
                                        }
                                      }
                                    }
                                  ]
                                }
                              },
                              {
                                "musicCarouselShelfRenderer": {
                                  "header": {
                                    "musicCarouselShelfBasicHeaderRenderer": {
                                      "title": {"runs": [{"text": "Singles & EPs"}]}
                                    }
                                  },
                                  "contents": [
                                    {
                                      "musicTwoRowItemRenderer": {
                                        "title": {"runs": [{"text": "Midnight Single"}]},
                                        "subtitle": {"runs": [{"text": "Single"}, {"text": " • "}, {"text": "2025"}]},
                                        "thumbnailRenderer": {
                                          "musicThumbnailRenderer": {
                                            "thumbnail": {"thumbnails": [{"url": "https://lh3.googleusercontent.com/s2025=w544"}]}
                                          }
                                        },
                                        "navigationEndpoint": {
                                          "browseEndpoint": {
                                            "browseId": "MPREb_s2025",
                                            "browseEndpointContextSupportedConfigs": {
                                              "browseEndpointContextMusicConfig": {"pageType": "MUSIC_PAGE_TYPE_ALBUM"}
                                            }
                                          }
                                        }
                                      }
                                    }
                                  ]
                                }
                              },
                              {
                                "musicShelfRenderer": {
                                  "title": {"runs": [{"text": "Top songs"}]},
                                  "bottomEndpoint": {
                                    "browseEndpoint": {"browseId": "VLPL_TOP_SONGS"}
                                  },
                                  "contents": [
                                    {
                                      "musicResponsiveListItemRenderer": {
                                        "thumbnail": {
                                          "musicThumbnailRenderer": {
                                            "thumbnail": {"thumbnails": [{"url": "https://lh3.googleusercontent.com/t1=w120"}]}
                                          }
                                        },
                                        "flexColumns": [
                                          {"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "Signature Track"}]}}},
                                          {"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "45M plays"}]}}}
                                        ],
                                        "playlistItemData": {"videoId": "top_v1"}
                                      }
                                    }
                                  ]
                                }
                              }
                            ]
                          }
                        }
                      }
                    }
                  ]
                }
              }
            }
            """.trimIndent()

        val page = YouTube.parseArtistResponse("UC_NE", strictIgnoreUnknownJson.decodeFromString<BrowseResponse>(artistJson))
        assertEquals("Nights & Echoes", page.artist.title)
        assertEquals("https://lh3.googleusercontent.com/banner=w1080", page.artist.thumbnail)
        assertEquals("https://lh3.googleusercontent.com/banner=w1080", page.bannerThumbnail)
        assertEquals("1.8M subscribers", page.subscriberCountText)
        assertEquals("4.2M monthly audience", page.monthlyAudienceText)
        assertEquals("Atmospheric indie project from Kathmandu.", page.description)
        assertEquals("RD_SHUF_ART", page.artist.shuffleEndpoint?.playlistId)
        assertEquals("RD_RAD_ART", page.artist.radioEndpoint?.playlistId)

        // Ordered cleanly: TOP_SONGS first, Albums & Singles next, RELATED_ARTISTS last
        assertEquals(
            listOf(
                ArtistPage.SectionKind.TOP_SONGS,
                ArtistPage.SectionKind.ALBUMS,
                ArtistPage.SectionKind.SINGLES,
                ArtistPage.SectionKind.RELATED_ARTISTS,
            ),
            page.sections.map { it.kind },
        )
        assertEquals("VLPL_TOP_SONGS", page.sections[0].moreEndpoint?.browseId)
        assertEquals("MPADUC_NE", page.sections[1].moreEndpoint?.browseId)
        assertEquals("albums_p", page.sections[1].moreEndpoint?.params)

        // Top song backfilled with artist instead of "45M plays"
        val topSong = page.sections[0].items.single() as SongItem
        assertEquals("top_v1", topSong.id)
        assertEquals("Nights & Echoes", topSong.artists.single().name)
        assertEquals("UC_NE", topSong.artists.single().id)

        // Album/Single year parsed cleanly without leaking "Single" or "2025" into artists
        val single2025 = page.sections[2].items.single() as AlbumItem
        assertEquals(2025, single2025.year)
        assertEquals(listOf("Nights & Echoes"), single2025.artists?.map { it.name })
        assertEquals("MPREb_s2025", (page.latestRelease as? AlbumItem)?.browseId)

        // Also test browseItems parsing on a grid/discography payload
        val discographyJson =
            """
            {
              "contents": {
                "singleColumnBrowseResultsRenderer": {
                  "tabs": [
                    {
                      "tabRenderer": {
                        "content": {
                          "sectionListRenderer": {
                            "contents": [
                              {
                                "gridRenderer": {
                                  "items": [
                                    {
                                      "musicTwoRowItemRenderer": {
                                        "title": {"runs": [{"text": "Older Album"}]},
                                        "subtitle": {"runs": [{"text": "Album"}, {"text": " • "}, {"text": "2021"}]},
                                        "thumbnailRenderer": {
                                          "musicThumbnailRenderer": {
                                            "thumbnail": {"thumbnails": [{"url": "https://lh3.googleusercontent.com/old=w544"}]}
                                          }
                                        },
                                        "navigationEndpoint": {
                                          "browseEndpoint": {
                                            "browseId": "MPREb_2021",
                                            "browseEndpointContextSupportedConfigs": {
                                              "browseEndpointContextMusicConfig": {"pageType": "MUSIC_PAGE_TYPE_ALBUM"}
                                            }
                                          }
                                        }
                                      }
                                    }
                                  ]
                                }
                              }
                            ]
                          }
                        }
                      }
                    }
                  ]
                }
              }
            }
            """.trimIndent()
        val discographyItems = YouTube.parseBrowseItemsResponse(strictIgnoreUnknownJson.decodeFromString(discographyJson))
        assertEquals(1, discographyItems.size)
        assertEquals(2021, (discographyItems.single() as AlbumItem).year)
    }

    @Test
    fun songItemArtists_preserveBrowseIdsAcrossSearchAndNextResponses() {
        val searchJson =
            """
            {
              "contents": {
                "tabbedSearchResultsRenderer": {
                  "tabs": [
                    {
                      "tabRenderer": {
                        "content": {
                          "sectionListRenderer": {
                            "contents": [
                              {
                                "musicShelfRenderer": {
                                  "contents": [
                                    {
                                      "musicResponsiveListItemRenderer": {
                                        "thumbnail": {
                                          "musicThumbnailRenderer": {
                                            "thumbnail": {"thumbnails": [{"url": "https://example.com/s1.jpg"}]}
                                          }
                                        },
                                        "flexColumns": [
                                          {"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "Search Song"}]}}},
                                          {
                                            "musicResponsiveListItemFlexColumnRenderer": {
                                              "text": {
                                                "runs": [
                                                  {"text": "Song"},
                                                  {"text": " • "},
                                                  {
                                                    "text": "Channel Artist",
                                                    "navigationEndpoint": {
                                                      "browseEndpoint": {
                                                        "browseId": "UC_CH1",
                                                        "browseEndpointContextSupportedConfigs": {
                                                          "browseEndpointContextMusicConfig": {"pageType": "MUSIC_PAGE_TYPE_USER_CHANNEL"}
                                                        }
                                                      }
                                                    }
                                                  },
                                                  {"text": " & "},
                                                  {
                                                    "text": "Guest Artist",
                                                    "navigationEndpoint": {
                                                      "browseEndpoint": {"browseId": "UC_GUEST2"}
                                                    }
                                                  },
                                                  {"text": " • "},
                                                  {"text": "3:45"}
                                                ]
                                              }
                                            }
                                          }
                                        ],
                                        "playlistItemData": {"videoId": "search_vid_1"}
                                      }
                                    }
                                  ]
                                }
                              }
                            ]
                          }
                        }
                      }
                    }
                  ]
                }
              }
            }
            """.trimIndent()

        val searchRes = YouTube.parseSearchResponse(strictIgnoreUnknownJson.decodeFromString<SearchResponse>(searchJson))
        val song = searchRes.items.single() as SongItem
        assertEquals(listOf("Channel Artist", "Guest Artist"), song.artists.map { it.name })
        assertEquals(listOf("UC_CH1", "UC_GUEST2"), song.artists.map { it.id })
        assertEquals(225, song.duration)

        val nextJson =
            """
            {
              "continuationContents": {
                "playlistPanelContinuation": {
                  "contents": [
                    {
                      "playlistPanelVideoRenderer": {
                        "videoId": "next_v2",
                        "title": {"runs": [{"text": "Queue Song"}]},
                        "shortBylineText": {
                          "runs": [
                            {
                              "text": "Queue Artist",
                              "navigationEndpoint": {"browseEndpoint": {"browseId": "UC_Q1"}}
                            },
                            {"text": " • "},
                            {
                              "text": "Queue Album",
                              "navigationEndpoint": {"browseEndpoint": {"browseId": "MPREb_Q1"}}
                            }
                          ]
                        },
                        "thumbnail": {"thumbnails": [{"url": "https://example.com/q2.jpg"}]}
                      }
                    }
                  ]
                }
              }
            }
            """.trimIndent()

        val nextRes = YouTube.parseNextResponse(WatchEndpoint(videoId = "next_v2"), strictIgnoreUnknownJson.decodeFromString<NextResponse>(nextJson))
        val nextSong = nextRes.result.items.single()
        assertEquals("Queue Artist", nextSong.artists.single().name)
        assertEquals("UC_Q1", nextSong.artists.single().id)
        assertEquals("MPREb_Q1", nextSong.album?.id)
    }
}
